#!/bin/sh
# Uruchamia bazę z db/compose.yaml ze zmiennymi z .env w katalogu głównym repo.
# Dodatkowe argumenty idą do `docker compose`, np. `db/up.sh down` albo `db/up.sh logs -f`.
set -eu
dir=$(cd "$(dirname "$0")" && pwd)
env_file="$dir/../.env"
[ -f "$env_file" ] || { echo "Brak $env_file (cp .env.example .env)" >&2; exit 1; }
[ $# -gt 0 ] || set -- up -d --wait
exec docker compose -f "$dir/compose.yaml" --env-file "$env_file" "$@"
