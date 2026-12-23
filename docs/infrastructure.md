# MBA infrastructure

How the Maracatu Baque Alagoano apps are hosted, deployed and operated. State as of 2026-10-16, during the
migration from Heroku (see [the design](superpowers/specs/2026-10-11-heroku-to-lambda-neon-design.md) and
[the plan](superpowers/plans/2026-10-11-heroku-to-lambda-neon.md)).

## Overview

```mermaid
flowchart LR
    subgraph Users
        Browser["Browser<br/>(members & admins)"]
        Android["Android app<br/>MBA-android"]
    end

    subgraph Cloudflare["Cloudflare (free plan)"]
        Web["Worker static assets<br/>mba-web.ti-baquealagoano.workers.dev<br/>Vue 3 build (dist/)"]
    end

    subgraph AWS["AWS account 'Maracatu Baque Alagoano' · us-east-1"]
        subgraph Prod["Stack mba-api"]
            URL["Lambda Function URL<br/>(public HTTPS)"]
            Fn["Lambda mba-api<br/>Java 21 · arm64 · 1 GB<br/>alias live · SnapStart"]
        end
        subgraph Dev["Stack mba-api-dev (temporary)"]
            DevURL["Function URL"] --> DevFn["Lambda mba-api-dev"]
        end
        Logs[("CloudWatch Logs")]
        S3[("S3 bucket for SAM packages<br/>objects expire after 30 days")]
        Budget["AWS Budget<br/>'MBA - gasto zero'"]
    end

    subgraph Neon["Neon (free plan) · project in us-east-1 · Postgres 18"]
        Main[("branch main<br/>database mba_api<br/>PRODUCTION")]
        DevBranch[("branch dev<br/>copy for tests")]
    end

    subgraph Heroku["Heroku (legacy, being retired)"]
        HWeb["baque-alagoano<br/>(old web, auto-deploy OFF)"]
        HApi["mba-api<br/>(old API)"]
        HPg[("Heroku Postgres<br/>frozen since 2026-10-12")]
    end

    Browser -->|HTML, JS, PDF| Web
    Browser -->|"JSON (CORS)"| URL
    Android -->|JSON| HApi
    URL --> Fn
    Fn -->|"JDBC · TLS · direct host"| Main
    DevFn -->|JDBC · TLS| DevBranch
    Fn -.-> Logs
    DevFn -.-> Logs
    Browser -.->|old address| HWeb
    HWeb -.-> HApi
    HApi -->|"JDBC (SPRING_DATASOURCE_*)"| Main
    HApi -. not used anymore .-> HPg
    Main -. "Reset from parent" .-> DevBranch
```

**Today:** the web app on Cloudflare and the Lambda are live; the Android app and the old Heroku web still call the
Heroku API, which already uses the Neon database. **Target:** Android also calls the Lambda, then Heroku is shut down
(only when the owner decides — see [Heroku retirement](#heroku-retirement)).

## Deployment flow

```mermaid
sequenceDiagram
    actor Dev as Developer
    participant Repo as MbaApi repo
    participant SAM as scripts/deploy.sh (SAM CLI)
    participant S3 as S3 SAM bucket
    participant CF as CloudFormation
    participant L as Lambda

    Dev->>Repo: commit + tests (./mvnw test)
    Dev->>SAM: scripts/deploy.sh --preview [--stage dev]
    SAM->>SAM: ./mvnw package → target/*-lambda.zip
    SAM->>S3: upload zip
    SAM->>CF: create change set (not executed)
    CF-->>Dev: list of changes
    Dev->>SAM: scripts/deploy.sh --execute [--stage dev]
    SAM->>CF: execute change set
    CF->>L: update function, publish version, move alias "live"
    L->>L: SnapStart snapshot of the initialized Spring app
```

The web app deploys itself: every push to the Cloudflare production branch of `TI-MBA/MBA-web` runs
`npm run build` and publishes `dist/` (configured in `wrangler.jsonc` of that repo).

## Environments

| | Production | Dev (tests) |
|---|---|---|
| Web | https://mba-web.ti-baquealagoano.workers.dev | — (run `npm run serve` locally) |
| API | `https://6tvfvvcjmjpcuwr4m2bd2iu7va0pijwx.lambda-url.us-east-1.on.aws/api` | `https://nirbdpz2vykhglb57f77e2qawa0oanyd.lambda-url.us-east-1.on.aws/api` |
| CloudFormation stack | `mba-api` | `mba-api-dev` — delete when not testing |
| Database | Neon branch `main`, database `mba_api` | Neon branch `dev`, database `mba_api` |
| Deploy | `scripts/deploy.sh --execute` | `scripts/deploy.sh --execute --stage dev` |

Before testing on dev, refresh its data in the Neon console: **Branches → dev → Reset from parent** (the connection
string does not change). The dev URL exposes a full copy of real data and the API has no access control, so keep the
dev stack only while testing (`sam delete --stack-name mba-api-dev --profile mba-admin --region us-east-1`).

## Accounts

| Service | Account | Notes |
|---|---|---|
| AWS | Maracatu Baque Alagoano (`2596-2726-9825`), region `us-east-1` | CLI profile `mba-admin` (pinned in `samconfig.toml`). Never deploy with the default profile. |
| Neon | Project in AWS `us-east-1`, Postgres 18 | Use the **direct** host (no `-pooler`): the pooler leaks session settings. Database `mba_api` uses ICU collation `en-US-u-ka-shifted` so names sort like the old Heroku database. |
| Cloudflare | Worker `mba-web` on `ti-baquealagoano.workers.dev` | Builds from GitHub `TI-MBA/MBA-web`. |
| GitHub | `TI-MBA/MBA-web`, `TI-MBA/MBA-android`, `gabe351/MbaApi` | |
| Heroku | apps `mba-api`, `baque-alagoano`, `test-volpi` | Legacy. |

## Configuration and secrets

Secrets are never committed. They live in local files (permissions `600`) on the deploying machine — keep a copy in a
password manager — and, once deployed, in the Lambda environment (CloudFormation `NoEcho` parameters).

| Value | Local source | Lambda variable |
|---|---|---|
| Neon production connection | `~/.mba-neon-us.env` (`NEON_DIRECT_URL='postgresql://…'`) | `DATASOURCE_URL`, `DATASOURCE_USERNAME`, `DATASOURCE_PASSWORD` |
| Neon dev connection | `~/.mba-neon-us-dev.env` | same, on `mba-api-dev` |
| Reset password default | `~/.mba-app-secrets.env` (`DEFAULT_PASSWORD`) | `DEFAULT_PASSWORD` |
| Delete-user token | `~/.mba-app-secrets.env` (`DEFAULT_TOKEN`) | `DEFAULT_TOKEN` |
| CORS origins | default in `template.yaml`, or `CORS_ALLOWED_ORIGINS` at deploy time | `CORS_ALLOWED_ORIGINS` |
| AWS credentials | `~/.aws/credentials`, profile `mba-admin` | — |

Values in `.env` files must be quoted (`'…'`): connection strings contain `&`.

## Costs

Target: **$0/month**. The AWS budget "MBA - gasto zero" e-mails when monthly spend exceeds US$0.01.

| Item | Cost |
|---|---|
| Lambda (both stacks), SnapStart for Java, Function URLs | Always-free tier (1M requests + 400,000 GB-s per month) |
| CloudWatch Logs | Free up to 5 GB/month |
| S3 SAM packages | ≈ $0.0013 per stored 56 MB package per month; lifecycle deletes them after 30 days |
| Neon | Free plan (storage shared between branches; compute sleeps after ~5 min idle) |
| Cloudflare | Free plan, unlimited static requests |
| Heroku (until retired) | Eco plan $5 + Basic dyno $7 + Postgres essential-1 $9 per month |

## Capacity and latency

- Lambda concurrency limit of the account: **10** simultaneous requests (AWS default for new accounts; an 11th gets
  HTTP 429). Observed peak on rehearsal days (Saturdays ~14:00–14:50 BRT, roll call): **3**. Raise it in
  *Service Quotas → AWS Lambda → Concurrent executions* if usage grows.
- The first request after a pause is slower: about 3 s after 33 idle minutes on the dev stack (SnapStart restore
  ~1.2 s plus opening database connections); later requests take ~0.3–0.6 s. If Neon is also asleep, add its
  wake-up time. Lambda re-initializes snapshots a few times after each deploy; each re-init validates the schema and
  briefly wakes Neon. Before each snapshot
  Spring Boot closes the database pool (CRaC hook, `org.crac`), so restored copies open fresh connections.
- **Response size limit**: Lambda responses are limited to 6 MB. `GET /api/presence` returns every presence and was
  3.5 MB on 2026-10-16 (30,442 presences, ~20 KB more per rehearsal), so it has roughly 120 rehearsals (~3 years) of
  headroom. Before it gets close, compress responses (gzip) or move the apps to `/api/presence/user/{id}`.
- Lambda and Neon must stay in the same region: per-query round trips across regions made `/api/user` exceed
  30 s when the database was in São Paulo and the app in the US.

## Runbooks

**Deploy the API** — `scripts/deploy.sh --preview`, review the change set, then `scripts/deploy.sh --execute`.

**See logs** — `aws logs tail /aws/lambda/<function-name> --follow --profile mba-admin --region us-east-1`
(function names: `aws lambda list-functions --profile mba-admin --region us-east-1`).

**Roll back the API** — redeploy the previous commit (`git checkout <commit> && scripts/deploy.sh --execute`).
Emergency (seconds): point the alias to the previous version,
`aws lambda update-alias --function-name <fn> --name live --function-version <N-1> --profile mba-admin --region us-east-1`;
the next `deploy.sh --execute` brings CloudFormation back in sync.

**Add a web origin (CORS)** — edit the `CorsAllowedOrigins` default in `template.yaml` and redeploy (`deploy.sh` always
passes it, so the stack picks up the new value). For a one-off value: `CORS_ALLOWED_ORIGINS=... scripts/deploy.sh --execute`.

**Rotate the Neon password** — reset it in the Neon console, update `~/.mba-neon-us.env`, run
`scripts/deploy.sh --execute`. **While Heroku `mba-api` still runs** (the Android app uses it), also update its
`SPRING_DATASOURCE_PASSWORD` config var, or Android loses access to the database.

**Compare two deployments** — `python3 scripts/compare-endpoints.py OLD_BASE NEW_BASE` (read-only).

**Test writes** — on the dev stack only: `python3 scripts/smoke-test-writes.py <dev-url>` (the URL is required;
creates and deletes its own 2099-12-31 test data).

## Heroku retirement

| Step | Status |
|---|---|
| API database moved to Neon (`SPRING_DATASOURCE_*` on Heroku `mba-api`) | Done 2026-10-12 |
| Web app on Cloudflare | Live; PR TI-MBA/MBA-web#6 pending |
| Heroku web auto-deploy from `main` | Turned off (merging would otherwise crash it) |
| Android app pointing to the Lambda | Pending (Task 12) |
| Scale down / delete Heroku apps, delete Heroku Postgres, cancel Eco plan | **Only when the owner says so** |
