#!/usr/bin/env bash
set -Eeuo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
ENV_FILE="${ENV_FILE:-.env.production}"
COMPOSE_FILE="docker-compose.production.yml"
BACKUP_DIR="${BACKUP_DIR:-$ROOT_DIR/backups}"
[[ -f "$ENV_FILE" ]] || { echo "Missing $ENV_FILE." >&2; exit 1; }
command -v gzip >/dev/null 2>&1 || { echo "gzip is required." >&2; exit 1; }
mkdir -p "$BACKUP_DIR"
chmod 700 "$BACKUP_DIR"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
output="$BACKUP_DIR/enterprise-management-$timestamp.sql.gz"
tmp="$output.tmp"
trap 'rm -f "$tmp"' EXIT
docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" exec -T db sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' | gzip -9 > "$tmp"
gzip -t "$tmp"
mv "$tmp" "$output"
chmod 600 "$output"
trap - EXIT
echo "Database backup created: $output"
echo "Copy it to encrypted off-server storage and test restores regularly."
