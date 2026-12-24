#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
echo "== Compose config =="
docker compose config --quiet
echo "== Backend tests =="
docker compose exec -T backend mvn -B test
echo "== Frontend build =="
docker compose exec -T frontend npm run build
echo "== Backend health =="
curl --fail --silent http://localhost:8080/actuator/health
printf '\nGates disponíveis passaram.\n'
