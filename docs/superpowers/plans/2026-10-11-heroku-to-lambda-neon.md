# Heroku → Lambda + Neon Migration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Run the MBA API, its database and the Vue frontend at $0/month by moving from Heroku to AWS Lambda (Function URL) + Neon Postgres + Cloudflare Pages.

**Architecture:** The existing Spring Boot app is upgraded to Boot 3 / Java 21 and wrapped by `aws-serverless-java-container-springboot3`, deployed with SAM behind a Lambda Function URL with SnapStart. Data moves via `pg_dump`/`pg_restore` to Neon; the hand-made `joinedRehearsalInformation` view is replaced by a JPQL query. Heroku keeps running in parallel until all clients are switched.

**Tech Stack:** Java 21, Spring Boot 3.5.x, Hibernate 6, Testcontainers (Postgres 17), AWS SAM, Lambda SnapStart, Neon, Cloudflare Pages, Vue 3 CLI, Android (Retrofit).

**Spec:** `docs/superpowers/specs/2026-10-11-heroku-to-lambda-neon-design.md`

## Global Constraints

- Java 21 (Lambda runtime `java21`, arch `arm64`); Spring Boot latest 3.5.x patch; `aws-serverless-java-container-springboot3` latest 2.x.
- The application never changes the production schema: `spring.jpa.hibernate.ddl-auto=validate`, hard-coded. When Hibernate 6 disagrees with the existing schema, change the **mapping**, never the schema. The only schema change in this plan is `DROP VIEW` in Task 13.
- Region: AWS `us-east-1` (N. Virginia) for Neon and Lambda — next to Heroku's US region (see spec §2; São Paulo was tried and rolled back).
- Hikari: `maximum-pool-size=2`, `minimum-idle=0`.
- Secrets are Lambda env vars from SAM `NoEcho` parameters. No Secrets Manager.
- Function URL: `AuthType: NONE`, Function URL CORS **not** configured (Spring handles CORS). `ReservedConcurrentExecutions: 5`. Memory 1024 MB, timeout 30 s.
- Until Task 10, Lambda responses must equal Heroku responses (JSON-normalized). Task 10 is the only intentional behavior change.
- JVM timezone is UTC everywhere (tests via surefire `-Duser.timezone=UTC`; Lambda default is UTC).
- Testcontainers image `postgres:17-alpine` → switch to `postgres:18-alpine` when resuming Task 7 (Neon runs 18.6).
- **Heroku is read-only until Task 13.** Nothing on Heroku (apps, dynos, Postgres add-on, data, config other than `DATASOURCE_*`) is deleted, scaled down or modified before Task 13, and Task 13 starts only after the human explicitly says so. **The Heroku database (add-on) is shut down only if the human says so, and only at the moment the human chooses** — no executor schedules, proposes a date for, or performs it on its own; each destructive step in Task 13 needs its own explicit go-ahead. Allowed Heroku commands before Task 13: `heroku pg:info`, `heroku config:get`, `heroku logs`, `heroku config:set DATASOURCE_URL/USERNAME/PASSWORD` (Task 2, reversible), and `pg_dump` reads of `DATABASE_URL`. Never run `pg_restore`, `psql` writes, `pg:reset`, `pg:copy`, `addons:destroy`, `apps:destroy` or `ps:scale` against Heroku before Task 13.
- Destructive Heroku/AWS/Neon commands are run by the human, after confirmation.
- Client repos: Vue = `/Users/gabrielrosa/Workspace/Vue/MBA-web` (`TI-MBA/MBA-web`), Android = `/Users/gabrielrosa/Workspace/Android/MBA-android` (`TI-MBA/MBA-android`). All other paths are relative to this repo.

## Review Focus

1. **First request after a long idle** (SnapStart restore + Neon suspended) must succeed, not 500 on a stale pooled connection → Task 8 Step 6.
2. **Hibernate 6 reading/writing existing columns** (enums stored as `int4`, `Instant` in `timestamp without time zone`) must round-trip unchanged → Task 6 `SchemaCompatibilityTest`.
3. **Date strings in JSON** (`rehearsalDate`, `Rehearsal.date`) must be identical to Heroku's → exact-string assertions in Task 3, diff in Task 9.
4. **Sign-in with existing BCrypt hashes** after the `SecurityConfig` rewrite → `UserSigninTest` in Task 3 (kept green through Task 5), real-account smoke in Task 9.
5. **Deep-link refresh on the static frontend** (reloading a client route) must load the app, not 404 → Task 11 Step 6.

---

## Phase 1 — Database to Neon

### Task 1: Copy Heroku Postgres to Neon and commit the schema

**Files:**
- Create: `db/schema.sql`
- Modify: `.gitignore` (add `backups/`)

**Interfaces:**
- Produces: `db/schema.sql` — schema-only dump of production (tables, sequences, view `joinedrehearsalinformation`), loaded by every Testcontainers test from Task 3 on. Neon connection strings for `main` (production) and `dev` branches.

- [ ] **Step 1: Install a Postgres 17 client** (local `pg_dump` is 14, which refuses newer servers)

Run: `brew install postgresql@17 && /opt/homebrew/opt/postgresql@17/bin/pg_dump --version`
Expected: `pg_dump (PostgreSQL) 17.x`. Use this binary path for all commands below.

- [ ] **Step 2: Record Heroku DB version and size**

Run: `heroku pg:info -a mba-api`
Expected: shows `PG Version` and `Data Size`. Check the size is below Neon's current free-tier storage limit; if not, stop and report.

- [ ] **Step 3: Create Neon project** (human, in Neon console): free tier, region per Global Constraints, Postgres major ≥ Heroku's. Note the **direct** (non-pooled) connection string.

- [ ] **Step 4: Announce a quiet window to users, then take a local backup**

```bash
mkdir -p backups
/opt/homebrew/opt/postgresql@17/bin/pg_dump -Fc --no-owner --no-acl "$(heroku config:get DATABASE_URL -a mba-api)" -f backups/heroku-$(date +%F).dump
```
Expected: non-empty `.dump` file. Add `backups/` to `.gitignore`.

- [ ] **Step 5: Restore into Neon**

Run: `/opt/homebrew/opt/postgresql@17/bin/pg_restore --no-owner --no-acl -d "$NEON_DIRECT_URL" backups/heroku-<date>.dump`
Expected: no errors except, at most, ones about Heroku-only extensions/schemas (`heroku_ext`) — report any other error.

- [ ] **Step 6: Verify the copy**

For each table `user_auth, roles, user_roles, payments, presence, rehearsal` run `SELECT count(*)` on both Heroku and Neon. Expected: identical counts.
Run on Neon: `SELECT viewname FROM pg_views WHERE viewname = 'joinedrehearsalinformation';` Expected: 1 row.
Run on Neon: `SELECT string_agg(n, ' < ' ORDER BY n) FROM (VALUES ('a'),('B'),('Á'),('b')) v(n);` Expected: `a < Á < b < B` (same as Heroku's en_US.UTF-8). If it prints `B < a < b < Á` (C/byte collation), recreate the Neon database with an en_US collation before restoring — otherwise every `ORDER BY name` list changes order.
For each table with an `id` column compare `SELECT max(id)` with its sequence's `last_value` (`\ds` lists sequences). Expected: `last_value >= max(id)`; otherwise `SELECT setval('<seq>', (SELECT max(id) FROM <table>));`.

- [ ] **Step 7: Create a Neon `dev` branch** (human, Neon console) from `main` — do it after Task 2's refreshed copy, so the branch has current data. Used for local `sam local` runs; production stays on `main`.

- [ ] **Step 8: Export the schema**

Run: `/opt/homebrew/opt/postgresql@17/bin/pg_dump --schema-only --no-owner --no-acl "$NEON_DIRECT_URL" > db/schema.sql`
Expected: contains `CREATE TABLE public.user_auth`, `CREATE VIEW public.joinedrehearsalinformation`. Remove any `heroku_ext` lines if present.

- [ ] **Step 9: Commit**

```bash
git add db/schema.sql .gitignore
git commit -m "Add production schema dump from Neon"
```

### Task 2: Point Heroku at Neon

> **Revised 2026-10-11 after Task 1 ran.** Heroku has no `DATASOURCE_URL` config var: the old app gets its DB from `SPRING_DATASOURCE_*`, which the Heroku Java buildpack derives from the add-on's `DATABASE_URL` (env vars beat `application.properties`). Run this task in a new quiet window agreed with the human; it changes production config (reversible).

**Files:** none (Heroku/Neon only).

Neon target: project in `us-east-1`, Postgres 18, database **`mba_api`** (ICU locale `en-US-u-ka-shifted` — sorts names exactly like Heroku). Always use the **direct** host (no `-pooler`): the pooler leaks session settings such as `search_path`. Use the Postgres 18 client (`/opt/homebrew/opt/postgresql@18/bin`).

- [ ] **Step 1: Confirm schema auto-update is off** — `heroku config:get DATASOURCE_INITIALIZATION -a mba-api` → `none` (was `none` on 2026-10-11).

- [ ] **Step 2: Start the quiet window, then refresh the copy** (human confirms; replaces only Neon's `mba_api` contents, Heroku is only read): fresh `pg_dump -Fc --no-owner --no-acl` of Heroku into `backups/`, then `pg_restore --clean --if-exists --no-owner --no-acl --schema=public --exit-on-error -d <mba_api direct URL> <dump>`.

- [ ] **Step 3: Verify** (same checks as Task 1 Step 6): per-table row count + `md5(string_agg(row::text ORDER BY id))` identical on both sides; sequences ≥ `max(id)`; key/unique/FK constraints identical (exclude `contype = 'n'`, PG18 not-null entries); view present; `SELECT name FROM user_auth ORDER BY name` identical on both sides.

- [ ] **Step 4: Switch** (human):

```bash
heroku config:set -a mba-api SPRING_DATASOURCE_URL="jdbc:postgresql://<neon-direct-host>/mba_api?sslmode=require" SPRING_DATASOURCE_USERNAME=<user> SPRING_DATASOURCE_PASSWORD=<password>
```

- [ ] **Step 5: Prove which DB the app uses.** After the dyno restarts, call `GET /api/rehearsal`; then on Neon `SELECT count(*) FROM pg_stat_activity WHERE datname = 'mba_api' AND application_name = 'PostgreSQL JDBC Driver'` → ≥ 1, and on Heroku Postgres the same query (its own db name) → 0. If Heroku still has the JDBC connections, the override did not apply: unset the three vars (rollback) and report.

- [ ] **Step 6: Smoke test** — `curl -s -o /dev/null -w '%{http_code}\n' https://mba-api.herokuapp.com/api/rehearsal` → `200`; log in to the web app and open a rehearsal's presence list. End the quiet window.

The Heroku Postgres add-on stays (unchanged, as a fallback) until Task 13.

Rollback: `heroku config:unset -a mba-api SPRING_DATASOURCE_URL SPRING_DATASOURCE_USERNAME SPRING_DATASOURCE_PASSWORD`. After the switch, new writes go only to Neon, so the Heroku DB becomes a frozen snapshot from the switch moment — a rollback after days of use needs a reverse `pg_dump` from Neon first.

---

## Phase 2 — API changes and Lambda

### Task 3: Characterization tests for every custom query (on current Boot 2.5 code)

These tests pin current behavior. They must **pass on the current code**. If one fails, the query behaves differently from what this plan expects — stop and report; do not change the query.

**Files:**
- Modify: `pom.xml` (Testcontainers BOM + `org.testcontainers:postgresql`, `org.testcontainers:junit-jupiter` test deps; surefire `<argLine>-Duser.timezone=UTC</argLine>`)
- Create: `src/test/java/com/gabea/mbaapi/repository/PostgresRepositoryTest.java`
- Create: `src/test/resources/fixtures/presence-fixture.sql`
- Create: `src/test/java/com/gabea/mbaapi/repository/PresenceRepositoryTest.java`
- Create: `src/test/java/com/gabea/mbaapi/repository/UserAuthRepositoryTest.java`
- Create: `src/test/java/com/gabea/mbaapi/repository/RehearsalRepositoryTest.java`
- Create: `src/test/java/com/gabea/mbaapi/repository/RehearsalInformationRepositoryTest.java`
- Create: `src/test/java/com/gabea/mbaapi/controller/UserSigninTest.java`

**Interfaces:**
- Consumes: `db/schema.sql` (Task 1).
- Produces: abstract `PostgresRepositoryTest` (other Postgres tests extend it); fixture data below (later tasks assert against it).

- [ ] **Step 1: Add test dependencies.** Testcontainers BOM, latest 1.21.x (must be ≥ the release that supports Docker Engine 29 / API ≥ 1.44). Boot 2.5 does not manage it, so import the BOM in `dependencyManagement`.

- [ ] **Step 2: Write `PostgresRepositoryTest`**: `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)`, `@Testcontainers`, `@Sql("/fixtures/presence-fixture.sql")`. One static `PostgreSQLContainer("postgres:17-alpine")` with `withCopyFileToContainer(MountableFile.forHostPath("db/schema.sql"), "/docker-entrypoint-initdb.d/schema.sql")`. `@DynamicPropertySource` sets datasource url/username/password, `spring.datasource.driver-class-name=org.postgresql.Driver`, `spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect`, `spring.jpa.hibernate.ddl-auto=none`, `spring.sql.init.mode=never` (the H2 test `application.properties` would otherwise apply).

- [ ] **Step 3: Write `fixtures/presence-fixture.sql`** — exact data (column names must match `db/schema.sql`; fill other NOT NULL columns with any valid value):

| user_auth.id | name | instrument (ordinal) | is_active |
|---|---|---|---|
| 1 | Ana | 4 (ALFAIA) | true |
| 2 | Bruno | 3 (CAIXA) | true |
| 3 | Carla | 0 (AGBE) | false |
| 4 | Davi | 2 (GONGUE) | true |

| rehearsal.id | date |
|---|---|
| 10 | 2026-01-10 |
| 11 | 2026-02-14 |
| 12 | 2026-03-31 |
| 13 | 2026-05-01 |
| 14 | 2026-04-01 |

(`rehearsal.date` is a `date` column in production — see `db/schema.sql`.)

| presence.id | rehearsal | user | type (0=PRESENT,1=ABSENT,2=OBSERVATION) |
|---|---|---|---|
| 100 | 10 | 1 | 0 |
| 101 | 10 | 2 | 1 |
| 102 | 10 | 3 | 2 |
| 103 | 11 | 1 | 0 |
| 104 | 11 | 2 | 0 |
| 105 | 12 | 1 | 1 |
| 106 | 12 | 2 | 0 |
| 107 | 13 | 1 | 0 |
| 108 | 14 | 2 | 0 |

Davi has no presences.

- [ ] **Step 4: Write the repository tests** (dates built in UTC: `2026-01-01T00:00Z` etc.):

`PresenceRepositoryTest`
- `findAllPresences_returnsAllNewestFirst`: size 9; first element id 107.
- `findByUserId_returnsUserPresencesNewestFirst`: `findByUserId(2).get()` ids `[108, 106, 104, 101]`; element 106 has `rehearsalDate == "2026-03-31T00:00:00.000"`, `userName == "Bruno"`, `type == PRESENT`.
- `findById_returnsProjection`: `findById(104).get()` → type `PRESENT`, userName `"Bruno"`, rehearsalDate `"2026-02-14T00:00:00.000"`.

`UserAuthRepositoryTest`
- `findActiveUsers_true_returnsActiveByName`: names `[Ana, Bruno, Davi]`.
- `findActiveUsers_null_returnsAllByName`: names `[Ana, Bruno, Carla, Davi]`.
- `usersNotOnRehearsal12`: `findAllInnerJoinPresenceWhereIsNotOnRehearsal(12).get()` → ids `[3, 4]`, names `[Carla, Davi]`, instruments `[AGBE, GONGUE]`.
- `usersOnRehearsal10`: `findAllInnerJoinPresenceWhereIsOnRehearsal(10).get()` → `(presenceId, userId, name, presenceType)` = `(100,1,Ana,PRESENT)`, `(101,2,Bruno,ABSENT)`, `(102,3,Carla,OBSERVATION)` in that order.

`RehearsalRepositoryTest`
- `countRehearsals_includesFinalDay`: `countRehearsals(2026-01-01, 2026-03-31).getTotalRehearsalCount() == 3` (rehearsal 14 on 2026-04-01 excluded).

`RehearsalInformationRepositoryTest`
- `presenceCount_includesFinalDay`: `findAllUsersWithPresenceCount(2026-01-01, 2026-03-31)` → `(name, instrument, present, absent, observation)` = `(Ana, ALFAIA, 2, 1, 0)`, `(Bruno, CAIXA, 2, 1, 0)`, `(Carla, AGBE, 0, 0, 1)`; Davi absent.

- [ ] **Step 5: Write `UserSigninTest`** (`@SpringBootTest @AutoConfigureMockMvc`, H2 test config):
- Setup (`@BeforeEach`, skip if `UserAuthRepository.existsByEmail` — the context is shared): create user via `UserService.create`.
- `signin_withCorrectPassword_returns200AndUser`: user (email `signin-test@example.com`, password `s3cret`, adminLevel 0, name `Signin Test`, ALFAIA, UP_TO_DATE); `POST /api/user/signin` `{"email":"signin-test@example.com","password":"s3cret"}` → 200, `$.email == "signin-test@example.com"`.
- `signin_withWrongPassword_returns401`: same user, password `wrong` → 401.

- [ ] **Step 6: Run**

Run: `./mvnw test`
Expected: all tests PASS. If Testcontainers cannot reach Docker with an API-version error, add `src/test/resources/docker-java.properties` with `api.version=1.44` and re-run.

- [ ] **Step 7: Commit**

```bash
git add pom.xml src/test
git commit -m "Add characterization tests for custom repository queries"
```

### Task 4: Replace the `joinedRehearsalInformation` view with JPQL

**Files:**
- Modify: `src/main/java/com/gabea/mbaapi/repository/PresenceRepository.java`
- Modify: `src/main/java/com/gabea/mbaapi/service/RehearsalInformationService.java`
- Delete: `src/main/java/com/gabea/mbaapi/model/entities/RehearsalInformation.java`, `src/main/java/com/gabea/mbaapi/repository/RehearsalInformationRepository.java`, `src/test/java/com/gabea/mbaapi/repository/RehearsalInformationRepositoryTest.java`
- Test: `src/test/java/com/gabea/mbaapi/repository/PresenceRepositoryTest.java`

**Interfaces:**
- Produces: `List<UserPresenceCountDto> PresenceRepository.countPresencesByUser(Date initialDate, Date finalDate)` (renamed parameter in Task 10).

- [ ] **Step 1: Write the failing test** `countPresencesByUser_matchesFormerViewQuery` in `PresenceRepositoryTest` with exactly the inputs and expectations of `presenceCount_includesFinalDay` (Task 3).

- [ ] **Step 2: Run** `./mvnw test -Dtest=PresenceRepositoryTest` — Expected: compilation FAIL (`countPresencesByUser` missing).

- [ ] **Step 3: Implement** `countPresencesByUser` with the JPQL from spec §6.1 (enum constants fully qualified, `GROUP BY u.id, u.name, u.instrument ORDER BY u.name`). Make `RehearsalInformationService.findAllUsersWithPresenceCount` call it. Delete the three files listed above.

- [ ] **Step 4: Run** `./mvnw test` — Expected: all PASS.

- [ ] **Step 5: Commit**

```bash
git add -A src
git commit -m "Replace joinedRehearsalInformation view with JPQL query"
```

### Task 5: Upgrade to Spring Boot 3.5 / Java 21

**Files:**
- Modify: `pom.xml`, `system.properties` (`java.runtime.version=21`, Heroku keeps using `main` so this is harmless)
- Modify: every file importing `javax.persistence|validation|transaction` (controllers, entities)
- Modify: `src/main/java/com/gabea/mbaapi/configuration/SecurityConfig.java`
- Test: `src/test/java/com/gabea/mbaapi/controller/ApiDocsTest.java`

**Interfaces:**
- Produces: `SecurityConfig` beans `SecurityFilterChain securityFilterChain(HttpSecurity)`, `PasswordEncoder passwordEncoder()`, `AuthenticationManager authenticationManager(AuthenticationConfiguration)`, `CorsConfigurationSource corsConfigurationSource()`. Remove the duplicate `encoder()` bean and the `CorsFilter` bean.

- [ ] **Step 1: Install JDK 21** — `brew install --cask corretto@21`; run Maven with `JAVA_HOME=$(/usr/libexec/java_home -v 21)` from now on. Bump `.mvn/wrapper/maven-wrapper.properties` to Maven 3.9.x.

- [ ] **Step 2: Write `ApiDocsTest`** (`@SpringBootTest @AutoConfigureMockMvc`): `GET /v3/api-docs` → 200 and body contains `"/api/rehearsal"`. Run on the old code: Expected PASS (springdoc 1.6 serves the same path).

- [ ] **Step 3: Update `pom.xml`**: parent `spring-boot-starter-parent` latest 3.5.x; `java.version` 21; replace `hibernate-validator` + `javax.validation:validation-api` with `spring-boot-starter-validation`; `springdoc-openapi-ui` → `springdoc-openapi-starter-webmvc-ui` latest 2.x compatible with Boot 3.5; remove `junit:junit`; remove the Testcontainers BOM import (Boot 3.5 manages Testcontainers).

- [ ] **Step 4: Replace imports** `javax.persistence` → `jakarta.persistence`, `javax.validation` → `jakarta.validation`, `javax.transaction` → `jakarta.transaction`. Run: `grep -rn "javax\." src` — Expected: no matches.

- [ ] **Step 5: Rewrite `SecurityConfig`** with the beans listed in Interfaces. Same behavior: CSRF disabled, CORS enabled, all requests `permitAll`, BCrypt, `DetailsConfig` as the `UserDetailsService`. CORS keeps today's origins, methods, headers and `allowCredentials(true)` for now (Task 6 makes origins configurable).

- [ ] **Step 6: Run** `./mvnw test`
Expected: all PASS, including Task 3 characterization tests and `UserSigninTest`. If `MbaApiApplicationTests` fails on H2 2.x keywords in `data.sql` (e.g. `date`, `value`), append `;NON_KEYWORDS=DATE,VALUE` to the H2 test URL. Characterization failures mean Hibernate 6 changed a query result: fix the mapping/query, never the expectation.

- [ ] **Step 7: Commit**

```bash
git add -A
git commit -m "Upgrade to Spring Boot 3.5 and Java 21"
```

### Task 6: Production config — schema validation, connection pool, configurable CORS

**Files:**
- Modify: `src/main/resources/application.properties`
- Modify: `src/main/java/com/gabea/mbaapi/configuration/SecurityConfig.java`
- Create: `src/test/java/com/gabea/mbaapi/SchemaCompatibilityTest.java`
- Create: `src/test/java/com/gabea/mbaapi/configuration/CorsConfigTest.java`

**Interfaces:**
- Produces: property `app.cors.allowed-origin-patterns` (comma-separated) bound from env var `CORS_ALLOWED_ORIGINS`, default `http://localhost:*`. Env vars consumed by the app: `DATASOURCE_URL`, `DATASOURCE_USERNAME`, `DATASOURCE_PASSWORD`, `DEFAULT_PASSWORD`, `DEFAULT_TOKEN`, `CORS_ALLOWED_ORIGINS`.

- [ ] **Step 1: Write `SchemaCompatibilityTest`** (`@SpringBootTest`, Testcontainers Postgres with `db/schema.sql` as in Task 3, `ddl-auto=validate`, `spring.sql.init.mode=never`):
- `contextLoads_withProductionSchema`: context starts.
- `user_roundTripsEnumsAndInstants`: save a `User` (instrument `MAESTRIA`, situation `AGREEMENT`, `createdAt = Instant.parse("2026-10-11T12:34:56.123456Z")`), flush, clear, reload → instrument `MAESTRIA`, situation `AGREEMENT`, `createdAt` equal; native `SELECT instrument FROM user_auth WHERE id = ?` returns `6`.

- [ ] **Step 2: Write `CorsConfigTest`** (`@SpringBootTest(properties = "app.cors.allowed-origin-patterns=https://allowed.example") @AutoConfigureMockMvc`):
- `preflight_fromAllowedOrigin_isAccepted`: `OPTIONS /api/rehearsal`, `Origin: https://allowed.example`, `Access-Control-Request-Method: GET` → 200, header `Access-Control-Allow-Origin == https://allowed.example`.
- `preflight_fromOtherOrigin_isRejected`: `Origin: https://evil.example` → 403.

- [ ] **Step 3: Run** `./mvnw test -Dtest='SchemaCompatibilityTest,CorsConfigTest'` — Expected: `CorsConfigTest` FAILS (property not used yet). `SchemaCompatibilityTest` may fail on type mismatches; record the messages.

- [ ] **Step 4: Implement**
- `application.properties`: `spring.jpa.hibernate.ddl-auto=validate` (literal, drop `DATASOURCE_INITIALIZATION`), `spring.jpa.show-sql=false`, `spring.datasource.hikari.maximum-pool-size=2`, `spring.datasource.hikari.minimum-idle=0`, `spring.datasource.hikari.max-lifetime=240000`, `spring.datasource.hikari.keepalive-time=0`, `app.cors.allowed-origin-patterns=${CORS_ALLOWED_ORIGINS:http://localhost:*}`. Fix the stray space in `default.token= ${DEFAULT_TOKEN:}`.
- `SecurityConfig.corsConfigurationSource()`: `setAllowedOriginPatterns` from the property; drop the hard-coded list.
- For each `SchemaCompatibilityTest` mismatch, adjust the entity mapping to the existing column type (e.g. `@JdbcTypeCode(SqlTypes.INTEGER)` on enum fields, `hibernate.type.preferred_instant_jdbc_type=TIMESTAMP`).

- [ ] **Step 5: Run** `./mvnw test` — Expected: all PASS.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "Validate schema, size pool for Lambda, make CORS origins configurable"
```

### Task 7: Lambda handler, packaging and SAM template

**Files:**
- Modify: `pom.xml` (add `com.amazonaws.serverless:aws-serverless-java-container-springboot3`; `maven-assembly-plugin` bound to `package`)
- Create: `src/assembly/lambda.xml`
- Create: `src/main/java/com/gabea/mbaapi/StreamLambdaHandler.java`
- Create: `src/test/java/com/gabea/mbaapi/StreamLambdaHandlerTest.java`
- Create: `template.yaml`, `samconfig.toml` (non-secret defaults only)

**Interfaces:**
- Produces: handler `com.gabea.mbaapi.StreamLambdaHandler::handleRequest`; artifact `target/MbaApi-0.0.1-SNAPSHOT-lambda.zip`; SAM parameters `DatasourceUrl`, `DatasourceUsername`, `DatasourcePassword`, `DefaultPassword`, `DefaultToken` (all `NoEcho`), `CorsAllowedOrigins`; stack output `FunctionUrl`.

- [ ] **Step 1: Write `StreamLambdaHandlerTest`**: build a Function URL (HTTP API v2) event with `AwsProxyRequestBuilder("/api/rehearsal", "GET").header("Accept", "application/json").toHttpApiV2RequestStream()`, call `new StreamLambdaHandler().handleRequest(in, out, new MockLambdaContext())`, parse `out` as `AwsProxyResponse` → `statusCode == 200`, body starts with `[`.

- [ ] **Step 2: Run** `./mvnw test -Dtest=StreamLambdaHandlerTest` — Expected: compilation FAIL.

- [ ] **Step 3: Implement `StreamLambdaHandler implements RequestStreamHandler`**: a static `SpringBootLambdaContainerHandler<HttpApiV2ProxyRequest, AwsProxyResponse>` created in a static initializer with `SpringBootLambdaContainerHandler.getHttpApiV2ProxyHandler(MbaApiApplication.class)` (static init runs before the SnapStart snapshot); `handleRequest` calls `handler.proxyStream(in, out, context)`.

- [ ] **Step 4: Run** `./mvnw test` — Expected: all PASS.

- [ ] **Step 5: Packaging.** `src/assembly/lambda.xml` produces a zip with `target/classes` at the root and runtime dependencies in `lib/`, **excluding** `org.apache.tomcat.embed:*` (Tomcat stays for local `spring-boot:run`). Keep `spring-boot-maven-plugin` but without `repackage` affecting the assembly input.
Run: `./mvnw -DskipTests package && unzip -l target/MbaApi-0.0.1-SNAPSHOT-lambda.zip | grep -E "StreamLambdaHandler|tomcat-embed"`
Expected: `StreamLambdaHandler.class` listed; no `tomcat-embed` jars.

- [ ] **Step 6: Write `template.yaml`** — one `AWS::Serverless::Function`: `CodeUri: target/MbaApi-0.0.1-SNAPSHOT-lambda.zip`, `Handler` as above, `Runtime: java21`, `Architectures: [arm64]`, `MemorySize: 1024`, `Timeout: 30`, `SnapStart: {ApplyOn: PublishedVersions}`, `AutoPublishAlias: live`, `ReservedConcurrentExecutions: 5`, `FunctionUrlConfig: {AuthType: NONE}` (no `Cors`), env vars `DATASOURCE_URL`, `DATASOURCE_USERNAME`, `DATASOURCE_PASSWORD`, `DEFAULT_PASSWORD`, `DEFAULT_TOKEN`, `CORS_ALLOWED_ORIGINS` from parameters, `JAVA_TOOL_OPTIONS: -XX:+TieredCompilation -XX:TieredStopAtLevel=1`. `CorsAllowedOrigins` default: `https://baque-alagoano.herokuapp.com,http://localhost:*`. Output `FunctionUrl` from the alias's URL.

- [ ] **Step 7: Validate and run locally against the Neon `dev` branch**

```bash
brew install aws-sam-cli
sam validate --lint
sam build
sam local start-api --parameter-overrides DatasourceUrl=<dev-jdbc-url> DatasourceUsername=<u> DatasourcePassword=<p> DefaultPassword=x DefaultToken=x
curl -s localhost:3000/api/rehearsal | head -c 200
```
Expected: `sam validate` passes; curl prints a JSON array of rehearsals. (If `start-api` doesn't route Function URL events, use `sam local invoke` with a v2 event file instead.)

- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "Add Lambda handler, zip packaging and SAM template"
```

### Task 8: Deploy to AWS

**Files:** `samconfig.toml` (region/stack name only).

- [ ] **Step 1: Check the AWS account plan** (human, Billing console): confirm whether the account is on the free plan or paid plan and that Lambda always-free usage applies. Report the result.

- [ ] **Step 2: Budget alert** (human): AWS Budgets → monthly cost budget, $1, email alert at 100% actual.

- [ ] **Step 3: Deploy**

Run: `sam build && sam deploy --guided --stack-name mba-api --region us-east-1` (secrets entered at the prompt; parameters point at Neon `main`; do not save secrets to `samconfig.toml`).
Expected: stack `CREATE_COMPLETE`, output `FunctionUrl`.

- [ ] **Step 4: Verify SnapStart**

Run: `aws lambda get-function-configuration --function-name <fn> --qualifier live --query 'SnapStart'`
Expected: `{"ApplyOn": "PublishedVersions", "OptimizationStatus": "On"}`.

- [ ] **Step 5: Smoke**: `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' <FunctionUrl>api/rehearsal` → `200`.

- [ ] **Step 6: Idle test**: wait ≥ 30 minutes with no traffic, repeat Step 5 twice. Expected: both `200`; record the first request's time. If the first returns 500 with a connection error in CloudWatch logs, add a CRaC `afterRestore` hook that soft-evicts the Hikari pool (`HikariPoolMXBean.softEvictConnections()`), redeploy, repeat.

- [ ] **Step 7: Commit** `samconfig.toml` if changed: `git commit -am "Add SAM deploy config"`.

### Task 9: Parity check Heroku vs Lambda and write-path smoke test

**Files:**
- Create: `scripts/compare-endpoints.sh`

**Interfaces:**
- Produces: `scripts/compare-endpoints.sh <old-base-url> <new-base-url>` (base URLs end with `/`); env `USER_ID`, `REHEARSAL_ID`; exit 0 when identical, 1 with a diff otherwise.

- [ ] **Step 1: Write the script.** For each path, `curl -s` both bases, normalize with `jq -S .`, `diff`. Paths: `api/user`, `api/user/active`, `api/user/$USER_ID`, `api/user/absentRehearsal/$REHEARSAL_ID`, `api/user/relatedRehearsal/$REHEARSAL_ID`, `api/payment`, `api/payment/user/$USER_ID`, `api/presence`, `api/presence/user/$USER_ID`, `api/rehearsal`, `api/rehearsal/$REHEARSAL_ID`, `api/rehearsal-info/presence-count?initialDate=2025-01-01&finalDate=2025-12-31`, `api/rehearsal-info/rehearsal-presence-count?initialDate=2025-01-01&finalDate=2025-12-31&percentage=50`, plus the same two for a range whose `finalDate` is the day of a real rehearsal.

- [ ] **Step 2: Run** (quiet time, no writes): `USER_ID=<id> REHEARSAL_ID=<id> scripts/compare-endpoints.sh https://mba-api.herokuapp.com/ <FunctionUrl>`
Expected: exit 0, no diff. Any diff blocks Task 10 — fix in code, redeploy, re-run.

- [ ] **Step 3: Write-path smoke on Lambda** (human or with human's test account): sign in with a real account (200); create a rehearsal → create presence for it → update presence → `POST api/presence/absentRehearsal/<id>` → delete presence(s) → delete rehearsal; create/update/delete a payment on a test user. Expected: each call 2xx; new IDs don't collide; final state equals initial state.

- [ ] **Step 4: Commit**

```bash
git add scripts/compare-endpoints.sh
git commit -m "Add Heroku vs Lambda endpoint comparison script"
```

---

## Phase 3 — End-date fix

### Task 10: Include rehearsals on the final date

> **Superseded (2026-10-11):** production `rehearsal.date` is a `date` column, so `date <= finalDate` already includes the final day; the bug only existed in the entity's assumed timestamp mapping. Task 3's `*_includesFinalDay` tests pin the correct behavior. No code change; skip this task.

**Files:**
- Create: `src/main/java/com/gabea/mbaapi/util/DateUtils.java`
- Modify: `src/main/java/com/gabea/mbaapi/repository/RehearsalRepository.java`, `src/main/java/com/gabea/mbaapi/repository/PresenceRepository.java`
- Modify: `src/main/java/com/gabea/mbaapi/service/RehearsalService.java`, `src/main/java/com/gabea/mbaapi/service/RehearsalInformationService.java`
- Test: `src/test/java/com/gabea/mbaapi/service/RehearsalCountServiceTest.java`; update `RehearsalRepositoryTest`, `PresenceRepositoryTest`

**Interfaces:**
- Produces: `static Date DateUtils.nextDay(Date date)` (adds 24 h). Repositories take an **exclusive** end: `countRehearsals(Date initialDate, Date endExclusive)` with `r.date < ?2`; `countPresencesByUser(Date initialDate, Date endExclusive)` with `r.date < :endExclusive`. Services keep their public signatures (inclusive `finalDate`) and call `nextDay`.

- [ ] **Step 1: Write the failing test** `RehearsalCountServiceTest` (extends `PostgresRepositoryTest`, `@Import({RehearsalService.class, RehearsalInformationService.class})`):
- `findRehearsalCount_includesRehearsalOnFinalDate`: `findRehearsalCount(2026-01-01, 2026-03-31, 50)` → `totalRehearsalCount == 3`, `requiredRehearsalCount == 1`; users `(name, present, absent, observation, isAble, missingRehearsal)` = `(Ana,2,1,0,true,0)`, `(Bruno,2,1,0,true,0)`, `(Carla,0,0,1,false,1)`. (Rehearsal 14 at `2026-04-01 00:00` stays excluded.)

- [ ] **Step 2: Run** `./mvnw test -Dtest=RehearsalCountServiceTest` — Expected: FAIL (`totalRehearsalCount` is 2).

- [ ] **Step 3: Implement** per Interfaces. Update `countRehearsals_currentlyExcludesFinalDay` → `countRehearsals_endExclusive` (`countRehearsals(2026-01-01, 2026-04-01) == 3`) and `countPresencesByUser_matchesFormerViewQuery` → `countPresencesByUser_endExclusive` (end `2026-04-01`: Ana `2,1,0`, Bruno `2,1,0`, Carla `0,0,1`).

- [ ] **Step 4: Run** `./mvnw test` — Expected: all PASS.

- [ ] **Step 5: Commit**

```bash
git add -A src
git commit -m "Count rehearsals on the final date of a range"
```

- [ ] **Step 6: Deploy** `sam build && sam deploy`; `curl` the `rehearsal-presence-count` range from Task 9 whose `finalDate` is a rehearsal day → total is one higher than Heroku's.

---

## Phase 4 — Clients

### Task 11: Vue app to Cloudflare Pages (repo `MBA-web`)

**Files (in `/Users/gabrielrosa/Workspace/Vue/MBA-web`):**
- Modify: `src/services/api.js` (`baseURL: process.env.VUE_APP_API_URL`)
- Create: `.env` (`VUE_APP_API_URL=<FunctionUrl>api`), `public/_redirects` (`/* /index.html 200`)
- Delete: `server.js`; remove `express` and the `start` script from `package.json`

- [ ] **Step 1: Make the changes above** on a new branch `migration/cloudflare-pages`.

- [ ] **Step 2: Build** `npm ci && npm run build` — Expected: `dist/index.html` and `dist/_redirects` exist; `grep -r "lambda-url" dist/js | head -1` finds the Function URL.

- [ ] **Step 3: Create the Pages project** (human): Cloudflare Pages → connect `TI-MBA/MBA-web` (branch `migration/cloudflare-pages` for preview), build command `npm run build`, output `dist`, env `NODE_VERSION=20`. Note the `*.pages.dev` URL.

- [ ] **Step 4: Allow the new origin** (in this repo): `sam deploy --parameter-overrides CorsAllowedOrigins="https://<project>.pages.dev,https://baque-alagoano.herokuapp.com,http://localhost:*"` (plus the secret parameters).

- [ ] **Step 5: Smoke**: open the Pages URL, sign in, open a rehearsal's presence list, open the finance screen. Expected: data loads, no CORS errors in the browser console.

- [ ] **Step 6: Deep link**: navigate to a client route, then reload the page. Expected: the same screen loads (no 404).

- [ ] **Step 7: Commit, push, merge** to the Pages production branch; tell users the new URL.

### Task 12: Android app points to Lambda (repo `MBA-android`)

**Files (in `/Users/gabrielrosa/Workspace/Android/MBA-android`):**
- Modify: `app/src/main/java/com/gabia/mbaproject/infrastructure/remote/api/RetrofitInstance.kt` (`BaseURL = "<FunctionUrl>"`, ending with `/`; update the swagger comment)
- Modify: `app/build.gradle` (bump `versionCode` / `versionName`)

- [ ] **Step 1: Change URL and version** on branch `migration/lambda-url`.
- [ ] **Step 2: Build and run on a device/emulator**: sign in, list rehearsals, open a rehearsal's users, register a presence and delete it. Expected: all work.
- [ ] **Step 3: Release** through the usual channel; message each user to update; keep a list of who confirmed.
- [ ] **Step 4: Commit, push, merge.**

---

## Phase 5 — Shut down Heroku

### Task 13: Decommission Heroku and drop the view

> **Gate:** do not start this task, and do not run any of its destructive steps (Step 2, Step 5), until the human explicitly says so for that step. The Heroku database is shut down only if and when the human says so.

**Files:**
- Modify: `db/schema.sql`, `system.properties` (delete — Heroku-only)

- [ ] **Step 1: Confirm no traffic**: all users confirmed (Task 12 Step 3) and `heroku logs -a mba-api --num 500 | grep "router" | tail` shows no API requests for ≥ 7 days besides your own.
- [ ] **Step 2: Scale down first** (human): `heroku ps:scale web=0 -a mba-api` and `heroku ps:scale web=0 -a baque-alagoano`. Wait ≥ 3 days for complaints.
- [ ] **Step 3: Check `test-volpi`** (human): decide whether it is still needed; it is on the same Eco plan.
- [ ] **Step 4: Final backup** of the Heroku DB (`pg_dump -Fc` as in Task 1 Step 4) and of Neon `main`; keep both in `backups/`.
- [ ] **Step 5: Destroy add-on, apps and cancel Eco plan** (human; irreversible; only if and when the human says so — the database add-on may be kept longer than the apps if the human prefers): `heroku addons:destroy heroku-postgresql -a mba-api`, `heroku apps:destroy -a mba-api`, `heroku apps:destroy -a baque-alagoano`, then cancel the Eco subscription in Billing. Next Heroku invoice: $0.
- [ ] **Step 6: Drop the view and remove Heroku origin**: on Neon `main`: `DROP VIEW joinedrehearsalinformation;`; re-export `db/schema.sql` (Task 1 Step 8); `sam deploy` with `CorsAllowedOrigins` without the herokuapp origin; delete `system.properties`.
- [ ] **Step 7: Run** `./mvnw test` — Expected: all PASS against the new `db/schema.sql`.
- [ ] **Step 8: Commit**

```bash
git add -A
git commit -m "Remove Heroku leftovers and drop joinedRehearsalInformation view"
```

---

## After this plan

Follow-up spec (spec §10): stop returning password hashes, real auth instead of `permitAll`, replace `DEFAULT_TOKEN` delete check and `DEFAULT_PASSWORD` reset flow.
