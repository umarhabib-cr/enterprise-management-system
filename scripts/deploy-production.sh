#!/usr/bin/env bash
set -Eeuo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
ENV_FILE="${ENV_FILE:-.env.production}"
COMPOSE_FILE="docker-compose.production.yml"
command -v docker >/dev/null 2>&1 || { echo "Docker is required." >&2; exit 1; }
docker compose version >/dev/null 2>&1 || { echo "Docker Compose plugin is required." >&2; exit 1; }
[[ -f "$ENV_FILE" ]] || { echo "Missing $ENV_FILE. Configure it from .env.production.example." >&2; exit 1; }
chmod 600 "$ENV_FILE"
if grep -Eq 'REPLACE_WITH|example\.com' "$ENV_FILE"; then
  echo "Replace all example secrets and domain values in $ENV_FILE." >&2
  exit 1
fi
# Never source dotenv files as shell code. Compose parses the file safely as configuration.
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" config --quiet
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" up -d --build
echo "Deployment containers started. Check status with docker compose --env-file $ENV_FILE -f $COMPOSE_FILE ps."
