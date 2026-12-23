# MBA API

Backend of the Maracatu Baque Alagoano apps: members, rehearsals, roll call (presences) and payments.
Spring Boot 3.5 on Java 21, running on **AWS Lambda** behind a Function URL, with a **Neon Postgres** database.
Used by the web app ([TI-MBA/MBA-web](https://github.com/TI-MBA/MBA-web)) and the Android app
([TI-MBA/MBA-android](https://github.com/TI-MBA/MBA-android)).

Hosting, environments, costs, secrets and runbooks: **[docs/infrastructure.md](docs/infrastructure.md)**.

## Project layout

| Path | What it is |
|---|---|
| `src/main/java/.../controller` | REST endpoints (`/api/...`) |
| `src/main/java/.../service`, `repository`, `model` | Business logic, Spring Data JPA repositories, entities and DTOs |
| `src/main/java/.../StreamLambdaHandler.java` | AWS Lambda entry point (passes Function URL requests to Spring) |
| `src/main/resources/application.properties` | Configuration, read from environment variables |
| `db/schema.sql` | The production schema. The app never changes it (`ddl-auto=validate`); mappings adapt to it |
| `template.yaml`, `samconfig.toml` | AWS SAM infrastructure (Lambda, Function URL, SnapStart) |
| `scripts/deploy.sh` | Build and deploy to AWS (`--preview` / `--execute`, `--stage dev`) |
| `scripts/compare-endpoints.py` | Read-only comparison of two deployments |
| `scripts/smoke-test-writes.py` | Write-path test that cleans up after itself (use on dev) |

## Requirements

- JDK 21 (e.g. `brew install openjdk@21`; set `JAVA_HOME` to it). Maven comes with the wrapper (`./mvnw`).
- Docker, for the tests that run on a real Postgres (Testcontainers).
- To deploy: AWS SAM CLI (`brew install aws-sam-cli`) and the AWS profile `mba-admin`.
- To work with the database: Postgres 18 client (`brew install postgresql@18`).

## Develop

```bash
./mvnw test
```

Tests use H2 for the application context and a Postgres 18 container loaded with `db/schema.sql` for every custom
query, the schema validation and the JSON date formats the apps depend on.

Run the API locally against the Neon **dev** branch (never production):

```bash
set -a; . ~/.mba-neon-us-dev.env; set +a
DATASOURCE_URL="jdbc:postgresql://$(echo "$NEON_DIRECT_URL" | sed -E 's#^postgresql://[^@]+@([^/]+)/.*#\1#')/mba_api?sslmode=require" \
DATASOURCE_USERNAME="$(echo "$NEON_DIRECT_URL" | sed -E 's#^postgresql://([^:]+):.*#\1#')" \
DATASOURCE_PASSWORD="$(echo "$NEON_DIRECT_URL" | sed -E 's#^postgresql://[^:]+:([^@]+)@.*#\1#')" \
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments=-Duser.timezone=UTC
```

Swagger UI: http://localhost:8080/swagger-ui/index.html

### Configuration

| Environment variable | Meaning |
|---|---|
| `DATASOURCE_URL`, `DATASOURCE_USERNAME`, `DATASOURCE_PASSWORD` | JDBC connection to Neon (direct host, database `mba_api`) |
| `DEFAULT_PASSWORD` | Password set by `PUT /api/user/resetPassword` |
| `DEFAULT_TOKEN` | Value of the `token` header required by `DELETE /api/user/{id}` |
| `CORS_ALLOWED_ORIGINS` | Comma-separated origin patterns allowed to call the API from a browser |

The JVM must run in UTC (Lambda does by default): date columns are mapped assuming UTC.

## Deploy

```bash
scripts/deploy.sh --preview              # shows the CloudFormation change set, changes nothing
scripts/deploy.sh --execute              # production (stack mba-api)
scripts/deploy.sh --execute --stage dev  # dev copy (stack mba-api-dev, Neon dev branch)
```

The script builds the zip, reads secrets from `~/.mba-neon-us.env` (or `~/.mba-neon-us-dev.env`) and
`~/.mba-app-secrets.env`, refuses Neon `-pooler` hosts, and deploys with the `mba-admin` profile to `us-east-1`.
After deploying, compare with the previous deployment:

```bash
python3 scripts/compare-endpoints.py <old-base-url> <new-base-url>
```

## API

All paths are under `/api`. Responses are JSON; dates are serialized as `yyyy-MM-ddT00:00:00.000+00:00`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/user/signin` | Sign in (`{email, password}`) → user, or 401 |
| POST | `/user/signup` | Create a member |
| GET | `/user`, `/user/active` | All members / active members, by name |
| GET, PUT | `/user/{id}` | Read / edit a member |
| DELETE | `/user/{id}` | Delete a member (header `token: DEFAULT_TOKEN`) |
| PUT | `/user/changePassword` | Change own password (`{email, password, newPassword}`) |
| PUT | `/user/resetPassword` | Reset a member's password to `DEFAULT_PASSWORD` |
| GET | `/user/relatedRehearsal/{rehearsalId}` | Members with a presence on a rehearsal |
| GET | `/user/absentRehearsal/{rehearsalId}` | Members without a presence on a rehearsal |
| GET, POST | `/rehearsal` | List / create rehearsals |
| GET, PUT, DELETE | `/rehearsal/{id}` | Read / edit / delete a rehearsal (deletes its presences) |
| GET, POST | `/presence` | List all / register a presence (`PRESENT`, `ABSENT`, `OBSERVATION`) |
| GET, PUT, DELETE | `/presence/{id}` | Read / change / delete a presence |
| GET | `/presence/user/{userId}` | Presences of a member |
| POST | `/presence/absentRehearsal/{rehearsalId}` | Mark everyone without a presence as `ABSENT` (end of roll call) |
| GET, POST | `/payment` | List all / register a payment |
| GET, PUT, DELETE | `/payment/{id}` | Read / edit / delete a payment |
| GET | `/payment/user/{userId}` | Payments of a member |
| GET | `/rehearsal-info/presence-count?initialDate&finalDate` | Presence counts per member (dates `yyyy-MM-dd`, inclusive) |
| GET | `/rehearsal-info/rehearsal-presence-count?initialDate&finalDate&percentage` | Same, plus who reached the required attendance |

## Known issues (planned follow-ups)

- **No access control in the API**: every endpoint accepts every request. Roles (`adminLevel`: 0 member, 1 admin,
  2 finance, 3 roll call, 4 mastery) are enforced only by the apps' screens.
- Sign-in and user endpoints return the BCrypt password hash.
- `resetPassword` sets the shared `DEFAULT_PASSWORD` without authentication; user deletion uses one shared token.
- Presence `rehearsalDate` strings look like `2026-03-31T12:03:00.00S` (a `to_char` pattern quirk the apps rely on).
- On Lambda, error responses produced by Spring's error page have no body (status codes are unchanged).
- `GET /api/presence` returns all presences (3.5 MB in 2026-10) and Lambda responses are limited to 6 MB: see
  [Capacity and latency](docs/infrastructure.md#capacity-and-latency).
