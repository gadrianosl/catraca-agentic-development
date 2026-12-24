#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
[ -f .env ] || cp .env.example .env
docker compose up -d --build --wait
attempt=0
until curl --fail --silent http://localhost:8080/actuator/health >/dev/null; do
  attempt=$((attempt + 1))
  [ "$attempt" -lt 30 ] || { echo "Backend não ficou saudável. Consulte docker compose logs backend"; exit 1; }
  sleep 2
done
echo "Backend: http://localhost:8080/actuator/health"
echo "Frontend: http://localhost:4200"
echo "MySQL: localhost:3306"
