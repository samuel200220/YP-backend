#!/usr/bin/env bash
set -euo pipefail

backend_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
env_file="$backend_dir/.env.local"
seed_file="$backend_dir/scripts/seed-test-data.sql"
compose_file="$backend_dir/docker-compose.yml"

if [[ ! -f "$env_file" ]]; then
    printf 'Missing %s. Copy .env.example to .env.local and configure it first.\n' "$env_file" >&2
    exit 1
fi

docker compose --env-file "$env_file" -f "$compose_file" exec -T db \
    sh -c 'exec psql --set ON_ERROR_STOP=1 --username="$POSTGRES_USER" --dbname="$POSTGRES_DB"' \
    < "$seed_file"
