#!/usr/bin/env bash
set -euo pipefail

# P0-T16 dev seed runner. Gated to dev profile; idempotent.
if [[ "${KC_SEED_PROFILE:-}" != "dev" ]]; then
  echo "Refusing to run: set KC_SEED_PROFILE=dev for local/dev only." >&2
  exit 2
fi

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
COMPOSE_FILE="${COMPOSE_FILE:-$ROOT_DIR/deploy/compose/docker-compose.dev.yml}"
ENV_FILE="${ENV_FILE:-$ROOT_DIR/deploy/compose/.env}"
SEED_SQL="${SEED_SQL:-$ROOT_DIR/scripts/seed/dev/seed-dev.sql}"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Missing $ENV_FILE. Copy deploy/compose/.env.example to deploy/compose/.env first." >&2
  exit 2
fi
if [[ ! -f "$SEED_SQL" ]]; then
  echo "Missing seed file: $SEED_SQL" >&2
  exit 2
fi

# shellcheck disable=SC1090
set -a; source "$ENV_FILE"; set +a
: "${POSTGRES_USER:?POSTGRES_USER required}"

echo "Applying dev seed (idempotent) to khmercraft..."
docker compose -f "$COMPOSE_FILE" exec -T postgres \
  sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d khmercraft' < "$SEED_SQL"
echo "Dev seed applied."
