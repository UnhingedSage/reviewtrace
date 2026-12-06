#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ ! -f .env.release ]]; then
  (umask 077; printf 'POSTGRES_DB=reviewtrace\nPOSTGRES_USER=reviewtrace\nPOSTGRES_PASSWORD=%s\nREVIEWTRACE_PORT=8090\n' "$(openssl rand -hex 24)" > .env.release)
fi
git check-ignore -q .env.release || { echo 'Release secrets must be ignored'; exit 1; }
exec docker compose --env-file .env.release -p reviewtrace-release -f compose.release.yml "$@"
