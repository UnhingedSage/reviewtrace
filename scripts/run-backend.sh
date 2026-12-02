#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
git check-ignore -q .env || { echo 'Refusing: .env is not ignored'; exit 1; }
set -a
source ./.env
set +a
docker compose up -d --wait
cd backend
exec ./mvnw spring-boot:run
