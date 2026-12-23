# Heroku → AWS Lambda + Neon Migration — Design

**Date:** 2026-10-11
**Status:** Draft, awaiting review

## 1. Goal

Run the MBA API, its database, and the Vue web frontend at **$0/month**, replacing the current Heroku setup ($21/month).

### Current cost (Heroku, monthly)

| Item | Cost |
|---|---|
| `mba-api` web dyno (Basic) | $7 |
| `heroku-postgresql:essential-1` | $9 |
| Eco Dynos Plan flat fee (covers `baque-alagoano` frontend and `test-volpi`) | $5 |
| **Total** | **$21** |

### Success criteria

- Heroku apps `mba-api` and `baque-alagoano` shut down, Postgres add-on removed, Eco plan cancelled.
- API, database and frontend cost $0/month under normal usage (AWS always-free tier + Neon free tier + Cloudflare Pages free tier).
- All existing endpoints return the same JSON as today (verified by side-by-side comparison), except the intentional end-date fix in §6.
- Vue web app and Android app work against the new API URL.
- No data lost in the database move.

### Non-goals

- DynamoDB (considered and rejected: large rewrite of join/aggregation queries for no extra savings).
- Security hardening (see §10, follow-up).
- Custom domain.

## 2. Decisions

| Decision | Choice | Reason |
|---|---|---|
| Compute | AWS Lambda, Java 21 managed runtime, SnapStart | Always-free tier (1M req, 400k GB-s/month); SnapStart cuts Spring cold start |
| HTTP entry | **Lambda Function URL** (no API Gateway) | Free with no 12-month expiry; API Gateway features unused |
| Database | **Neon** Postgres, free tier | Keeps JPA and existing SQL; no rewrite |
| Framework | **Upgrade to Spring Boot 3.x** (latest 3.x supported by `aws-serverless-java-container-springboot3`) | Boot 2.5 unsupported on Java 21; Boot 2.x is EOL |
| Lambda adapter | `aws-serverless-java-container-springboot3` | Reuses existing controllers unchanged |
| Deployment | AWS SAM (`template.yaml` in repo, `sam deploy`) | Infra as code, simple CLI |
| Frontend | Cloudflare Pages (static `dist/`) | Free; SPA fallback via `_redirects`; removes Express dyno |
| Android URL change | Release app update, keep Heroku running in parallel a few weeks | Few users; can be asked directly to update |
| `joinedRehearsalInformation` view | Replace with JPQL query, delete view | Hidden DB object not in repo; see §6 |

Region: AWS `us-east-1` (N. Virginia) for both Neon and Lambda. Decided 2026-10-11 after a switch attempt with Neon in `sa-east-1`: the Heroku app runs in Heroku's US region and per-query round trips US↔São Paulo made `/api/user` (one roles query per user) exceed Heroku's 30 s limit. `us-east-1` keeps the database-first order working and gives users the same latency as today's Heroku US app.

## 3. Target architecture

```
Vue static build ──► Cloudflare Pages                    ($0)
Vue + Android ──HTTPS──► Lambda Function URL (alias)     ($0)
                            └─ Spring Boot 3 / Java 21 / SnapStart
                                   └─ JDBC (Hikari, max 2) ──► Neon Postgres ($0)
```

## 4. Migration phases

Each phase is independently reversible. Heroku stays untouched (apps, dynos, Postgres add-on and its data) until Phase 5, which starts only on explicit go-ahead. The Heroku database is shut down only if and when the owner says so. Backup and copy only read from Heroku.

### Phase 1 — Database to Neon

1. Create Neon project (free tier) in the chosen region.
2. Check current Heroku DB size against the Neon free-tier storage limit.
3. Take a local backup: `pg_dump` of Heroku Postgres (keep the file).
4. Put the API in a quiet window (announce to users; no writes during copy).
5. `pg_dump --no-owner --no-acl` from Heroku → `pg_restore` into Neon.
6. Verify on Neon:
   - row counts per table match Heroku (`user_auth`, `roles`, `user_roles`, `payments`, `presence`, `rehearsal`);
   - view `joinedrehearsalinformation` exists (still needed by the Heroku app until Phase 5);
   - every identity/serial sequence value ≥ `MAX(id)` of its table.
7. Export Neon schema to `db/schema.sql` in the repo (documentation of the real schema).
8. Set Heroku `DATASOURCE_URL`/`USERNAME`/`PASSWORD` to Neon; confirm `DATASOURCE_INITIALIZATION` is `none` or `validate`; smoke-test web app.
9. Keep the Heroku Postgres add-on unchanged as a fallback; it is removed in Phase 5.

**Rollback:** point Heroku env vars back to Heroku Postgres (until step 9).

### Phase 2 — API code changes and Lambda deploy

Order matters: tests first, then refactor, then upgrade, then Lambda.

1. **Characterization tests (Testcontainers Postgres)** for every custom query, run against the *current* code:
   - `PresenceRepository`: `findAllPresences`, `findByUserId`, `findById`
   - `UserAuthRepository`: `findActiveUsers`, `findAllInnerJoinPresenceWhereIsNotOnRehearsal`, `findAllInnerJoinPresenceWhereIsOnRehearsal`
   - `RehearsalRepository.countRehearsals`
   - `RehearsalInformationRepository.findAllUsersWithPresenceCount` (test schema creates the view)
   - Use a recent Testcontainers version: local Docker Engine is 29.x (minimum API 1.44), which older Testcontainers releases cannot talk to.
2. **Replace the view** (§6). Same tests must pass unchanged.
3. **Upgrade to Spring Boot 3.x / Java 21** (§5.1). Same tests must pass.
4. **Add Lambda handler, packaging, SAM template** (§5.2–5.5).
5. Deploy to AWS; Lambda uses Neon.
6. **Parallel run:** Heroku and Lambda both against Neon. Run the comparison script (§7) — responses must match.

**Rollback:** clients still use Heroku; just don't switch.

### Phase 3 — End-date fix (§6.2)

Deploy the fix to Lambda only, after Phase 2 parity is confirmed.

### Phase 4 — Clients switch

1. Vue: move base URL to `VUE_APP_API_URL`, build, deploy `dist/` to Cloudflare Pages with `_redirects` (`/* /index.html 200`). Remove `server.js` and `express`.
2. Update Spring CORS allowed origins to the Cloudflare Pages URL (+ localhost).
3. Android (`Android/MBA-android`, `RetrofitInstance.kt`): set new base URL, release update, ask users directly to update.

**Rollback:** revert client URLs to Heroku.

### Phase 5 — Shut down Heroku (saves all $21)

Once all users are confirmed on the updated Android app and the web app is on Cloudflare:

1. Scale down, take a final backup of the Heroku DB, then remove the Postgres add-on and delete `mba-api` and `baque-alagoano`.
2. Cancel Eco Dynos plan (check `test-volpi` first — it's also on the plan).
3. Drop the `joinedrehearsalinformation` view from Neon and update `db/schema.sql`.

This is the only hard-to-reverse phase.

## 5. API changes

### 5.1 Spring Boot 3 / Java 21 upgrade

- `pom.xml`: Spring Boot parent → latest 3.x supported by the adapter; `java.version` 21.
- `javax.persistence|validation|transaction` → `jakarta.*`.
- Remove explicit `hibernate-validator 7.0.1` and `javax.validation:validation-api`; add `spring-boot-starter-validation`.
- `springdoc-openapi-ui 1.6.9` → `springdoc-openapi-starter-webmvc-ui` 2.x.
- Remove the unused `junit:junit` 4 dependency (all tests already use JUnit 5).
- `SecurityConfig`: replace `WebSecurityConfigurerAdapter` with a `SecurityFilterChain` bean. Behavior unchanged: CSRF disabled, CORS enabled, `permitAll`, BCrypt, `AuthenticationManager` bean (via `AuthenticationConfiguration`) for sign-in.
- CORS: `setAllowedOriginPatterns` with the frontend URL(s) and `http://localhost:*`; drop the `"**"` entry.
- Spring 6 no longer matches trailing slashes by default; check Vue/Android calls for trailing slashes (covered by the comparison script and client smoke tests).
- Hibernate 6: verify enum ordinal mapping, `Date` columns and native-query interface projections via the tests from Phase 2 step 1.

### 5.2 Lambda handler

New class `StreamLambdaHandler` implementing `RequestStreamHandler`, using `SpringBootLambdaContainerHandler` to dispatch Function URL events (payload v2) to the existing controllers. Controllers and services are unchanged.

### 5.3 Packaging

Follow the AWS `aws-serverless-java-container` Spring Boot 3 sample: zip with `lib/` dependencies via `maven-assembly-plugin`; remove `spring-boot-maven-plugin` repackaging (or skip it for the Lambda build).

### 5.4 Configuration

| Property | Lambda value |
|---|---|
| `spring.datasource.url/username/password` | Lambda env vars from SAM `NoEcho` parameters |
| `spring.jpa.hibernate.ddl-auto` | **`validate`** (hard-coded, not from env) |
| `spring.jpa.show-sql` | `false` |
| `spring.datasource.hikari.maximum-pool-size` | `2` |
| `spring.datasource.hikari.minimum-idle` | `0` |
| Hikari `max-lifetime` / `keepalive-time` | below Neon idle timeout so stale connections get evicted |
| `default.password`, `default.token` | env vars (`NoEcho`) |

No Secrets Manager (costs per secret).

### 5.5 SAM template (`template.yaml`)

- Function: runtime `java21`, arch `arm64`, memory 1024 MB (tune after measuring), timeout 30 s.
- `SnapStart: ApplyOn: PublishedVersions`, `AutoPublishAlias: live`.
- `FunctionUrlConfig: AuthType: NONE` on the alias. Function URL CORS **not** configured (Spring handles CORS).
- `ReservedConcurrentExecutions: 5` — caps cost under abuse.
- Separate AWS Budgets alert at $1 (configured once, manually or in template).

### 5.6 SnapStart and DB connections

Connections opened during init are frozen in the snapshot and stale after restore. Mitigations: `minimum-idle=0`, Hikari connection validation, and if tests show stale connections, a CRaC `afterRestore` hook that evicts the pool. Explicitly tested (§7).

## 6. Removing the `joinedRehearsalInformation` view

### 6.1 Replacement

The view (created manually in production, not in the repo) is an inner join `user_auth ⋈ presence ⋈ rehearsal`. Its only consumer is `RehearsalInformationRepository.findAllUsersWithPresenceCount`. The `RehearsalInformation` `@Subselect` entity exists only to give the repository an entity type.

Replace with JPQL in `PresenceRepository`:

```java
@Query("SELECT u.name AS name, u.instrument AS instrument, " +
       "SUM(CASE WHEN p.type = com.gabea.mbaapi.model.enums.PresenceType.PRESENT THEN 1 ELSE 0 END) AS presenceCount, " +
       "SUM(CASE WHEN p.type = com.gabea.mbaapi.model.enums.PresenceType.ABSENT THEN 1 ELSE 0 END) AS absentCount, " +
       "SUM(CASE WHEN p.type = com.gabea.mbaapi.model.enums.PresenceType.OBSERVATION THEN 1 ELSE 0 END) AS observationCount " +
       "FROM Presence p JOIN p.user u JOIN p.rehearsal r " +
       "WHERE r.date >= :initialDate AND r.date <= :finalDate " +
       "GROUP BY u.id, u.name, u.instrument ORDER BY u.name")
List<UserPresenceCountDto> countPresencesByUser(Date initialDate, Date finalDate);
```

- `RehearsalInformationService` calls the new method.
- Delete `RehearsalInformation` entity and `RehearsalInformationRepository`.
- Semantics preserved: only users with ≥1 presence in range, same counts, ordered by name.

### 6.2 End-date fix (Phase 3)

**Bug:** `finalDate` is parsed from `yyyy-MM-dd` as midnight; `rehearsal.date` is a timestamp, so rehearsals *on* the final date are excluded from both `countRehearsals` and the per-user counts.

**Fix:** use a half-open range `r.date >= :initialDate AND r.date < :finalDatePlusOneDay` in both queries, computing `finalDate + 1 day` in `RehearsalInformationController`/service. Test: a rehearsal at 19:00 on the final date is counted. JVM timezone stays UTC (same as Heroku).

## 7. Testing

- **Unit/integration:** Testcontainers Postgres tests from Phase 2 step 1; existing JUnit 5 tests keep running on H2. All must pass after each of: view replacement, Boot 3 upgrade, Lambda packaging.
- **Local Lambda:** `sam build` + `sam local start-api` (or invoke with a Function URL event) to smoke-test the handler.
- **Comparison script** (`scripts/compare-endpoints.sh`): calls read-only endpoints on Heroku and Lambda URLs (users, active users, user by id, payments, presences, rehearsals, users absent/present on a rehearsal, presence-count, rehearsal-presence-count for a few date ranges) and diffs JSON. Must be identical before Phase 3.
- **Cold start / stale connections:** after the function has been idle ≥ 30 min, first request succeeds; record latency.
- **Write paths:** manual smoke test of sign-in, create/update/delete rehearsal, presence and payment on Lambda using a test user, then clean up.
- **Clients:** web app on Cloudflare Pages (incl. deep-link refresh on a client route) and Android app against Lambda.

## 8. Risks

| Risk | Mitigation |
|---|---|
| Neon free-tier limits (storage, compute hours) change or are exceeded | Check DB size in Phase 1; fallback is Neon's lowest paid tier or another free Postgres host |
| Neon auto-suspend + Lambda cold start → slow first request | Accepted; measured in §7 |
| AWS account plan (free plan vs paid) affects billing | Check account plan before Phase 2; Budgets alert at $1 |
| Stale DB connections after SnapStart restore | §5.6; explicit test |
| Users on old Android app after Heroku shutdown | Phase 5 waits for confirmed updates |
| Hibernate 6 behavior changes in queries | Characterization tests before upgrade |

## 9. Rollback summary

Phases 1–4: revert env vars or client URLs to Heroku. Phase 5 is final; do it only after Phases 1–4 have run cleanly for a few weeks.

## 10. Follow-up (separate spec, after migration)

- Stop returning the password hash from sign-in and user endpoints.
- Real authentication/authorization (e.g., JWT) instead of `permitAll`.
- Replace the static `DEFAULT_TOKEN` delete check.
- Replace the fixed `DEFAULT_PASSWORD` reset flow.
