#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "${SCRIPT_DIR}"

load_env_file() {
  local env_file="$1"
  if [[ -f "${env_file}" ]]; then
    # shellcheck disable=SC1090
    set -a
    source "${env_file}"
    set +a
  fi
}

load_env_file "${SCRIPT_DIR}/../.env"
load_env_file "${SCRIPT_DIR}/.env"

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8090}"
KEYCLOAK_REALM="${KEYCLOAK_REALM:-privybot}"
KEYCLOAK_CLIENT_ID="${KEYCLOAK_CLIENT_ID:-spa-client}"
REDIS_HOST="${REDIS_HOST:-localhost}"
REDIS_PORT="${REDIS_PORT:-6379}"
RATE_LIMIT_REQUESTS="${RATE_LIMIT_REQUESTS:-100}"
RATE_LIMIT_WINDOW="${RATE_LIMIT_WINDOW:-60}"
CORS_ORIGINS="${CORS_ORIGINS:-http://localhost:3000}"
GATEWAY_PORT="${GATEWAY_PORT:-8080}"

exec ./gradlew bootRun \
  -Dspring-boot.run.jvmArguments="\
-DKEYCLOAK_URL=${KEYCLOAK_URL} \
-DKEYCLOAK_REALM=${KEYCLOAK_REALM} \
-DKEYCLOAK_CLIENT_ID=${KEYCLOAK_CLIENT_ID} \
-DREDIS_HOST=${REDIS_HOST} \
-DREDIS_PORT=${REDIS_PORT} \
-DRATE_LIMIT_REQUESTS=${RATE_LIMIT_REQUESTS} \
-DRATE_LIMIT_WINDOW=${RATE_LIMIT_WINDOW} \
-DCORS_ORIGINS=${CORS_ORIGINS} \
-DGATEWAY_PORT=${GATEWAY_PORT}" \
  "$@"

