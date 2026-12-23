#!/usr/bin/env bash
# Deploys the MBA API to AWS Lambda with SAM (account/profile/region come from samconfig.toml).
#
# Secrets are read from local files (never committed):
#   ~/.mba-neon-us.env      NEON_DIRECT_URL='postgresql://user:password@host/neondb?sslmode=require'  (production)
#   ~/.mba-neon-us-dev.env  same format, Neon "dev" branch                                         (--stage dev)
#   ~/.mba-app-secrets.env  DEFAULT_PASSWORD=...  DEFAULT_TOKEN=...
#
# Usage:
#   scripts/deploy.sh --preview [--stage dev]   build, upload and create a CloudFormation change set without executing it
#   scripts/deploy.sh --execute [--stage dev]   build, upload and deploy (no interactive confirmation)
# Stage "prod" (default) deploys stack mba-api; stage "dev" deploys stack mba-api-dev against the Neon dev branch.
# CORS origins come from the CorsAllowedOrigins default in template.yaml; CORS_ALLOWED_ORIGINS overrides it once.
# Extra arguments after the mode/stage are passed to `sam deploy`.
set -euo pipefail

mode="${1:-}"
case "$mode" in
  --preview) sam_flags=(--no-execute-changeset --no-confirm-changeset) ;;
  --execute) sam_flags=(--no-confirm-changeset) ;;
  *) echo "usage: $0 --preview|--execute" >&2; exit 2 ;;
esac

shift
stage=prod
if [ "${1:-}" = "--stage" ]; then
  stage="${2:?--stage needs prod or dev}"
  shift 2
fi
case "$stage" in
  prod) neon_env="$HOME/.mba-neon-us.env";     stack=mba-api ;;
  dev)  neon_env="$HOME/.mba-neon-us-dev.env"; stack=mba-api-dev ;;
  *) echo "unknown stage: $stage" >&2; exit 2 ;;
esac

cd "$(dirname "$0")/.."

set -a
. "$neon_env"
. "$HOME/.mba-app-secrets.env"
set +a

# postgresql://user:password@host/db?params  ->  JDBC URL for the mba_api database on the direct (non-pooler) host
rest="${NEON_DIRECT_URL#postgresql://}"
creds="${rest%%@*}"
host="${rest#*@}"
host="${host%%/*}"
case "$host" in *-pooler.*) echo "refusing to deploy with a -pooler host; use the direct host" >&2; exit 1 ;; esac
db_url="jdbc:postgresql://${host}/mba_api?sslmode=require"
db_user="${creds%%:*}"
db_password="${creds#*:}"

overrides=(
  "DatasourceUrl=${db_url}"
  "DatasourceUsername=${db_user}"
  "DatasourcePassword=${db_password}"
  "DefaultPassword=${DEFAULT_PASSWORD}"
  "DefaultToken=${DEFAULT_TOKEN}"
)
# Always pass the CORS origins: on an existing stack SAM reuses a parameter's previous value when it is not passed,
# so an edited default in template.yaml would otherwise be ignored.
cors="${CORS_ALLOWED_ORIGINS:-$(awk '/^  CorsAllowedOrigins:/{f=1} f && /Default:/{sub(/.*Default: */, ""); print; exit}' template.yaml)}"
if [ -z "$cors" ]; then echo "could not determine CORS origins" >&2; exit 1; fi
overrides+=("CorsAllowedOrigins=${cors}")

./mvnw -q -DskipTests clean package
echo "Deploying stage '$stage' (stack $stack) with database host $host"
sam deploy "${sam_flags[@]}" --stack-name "$stack" --parameter-overrides "${overrides[@]}" "$@"
