#!/usr/bin/env bash
# Checks the Flyway migrations on a local PostgreSQL container before a release (see docs/ops/schema-migrations.md).
# Runs the application with the dev-postgres profile (ddl-auto: validate) on three scratch databases:
#   empty                 - V1 and all later migrations are applied;
#   copy of the working DB - baseline, then the migrations after V1;
#   copy of the prod schema (optional, a pg_dump --schema-only file) - the same as prod gets.
# Usage: docs/ops/check-migrations.sh [path/to/schema-prod.sql]
# Environment: PG_CONTAINER (default docker-db-1), PG_USER (default postgres), SOURCE_DB (default iks_db),
#              DOCKER (default "wsl -e docker"; set to "docker" when Docker runs on this machine), PG_PORT (default 5444).
set -u

PG_CONTAINER=${PG_CONTAINER:-docker-db-1}
PG_USER=${PG_USER:-postgres}
SOURCE_DB=${SOURCE_DB:-iks_db}
PG_PORT=${PG_PORT:-5444}
DOCKER=${DOCKER:-wsl -e docker}
PROD_SCHEMA=${1:-}
PREFIX=iks_migcheck
FAILED=0

psql_run() { $DOCKER exec -i "$PG_CONTAINER" psql -U "$PG_USER" -d postgres -q "$@" 2>&1 | tr -d '\0'; }

drop_all() {
  for suffix in fresh copy prod; do
    psql_run -c "DROP DATABASE IF EXISTS ${PREFIX}_${suffix};" > /dev/null
  done
}

run_app() { # $1 database, $2 label
  local log
  log=$(mktemp)
  TEST_TELEGRAM_BOT_TOKEN=${TEST_TELEGRAM_BOT_TOKEN:-1234567890:abcdefghij} \
  TEST_TELEGRAM_BOT_NAME=${TEST_TELEGRAM_BOT_NAME:-migcheck} \
  TEST_TELEGRAM_ADMIN_ID=${TEST_TELEGRAM_ADMIN_ID:-1} \
  timeout 180 mvn -o -q spring-boot:run -Dspring-boot.run.profiles=dev-postgres \
    -Dspring-boot.run.jvmArguments=-Duser.timezone=UTC \
    -Dspring-boot.run.arguments="--spring.datasource.url=jdbc:postgresql://localhost:${PG_PORT}/$1 --app.enable.service=false --server.port=8199" \
    > "$log" 2>&1
  echo "== $2 ($1)"
  grep -E "Migrating schema|baselined|Successfully applied|up to date|Schema-validation|FlywayException|Tomcat started" "$log" | cut -c1-180
  if grep -qE "Schema-validation|FlywayException|Migration .* failed" "$log" || ! grep -q "Tomcat started" "$log"; then
    echo "FAILED: $2"; FAILED=1
  fi
  rm -f "$log"
}

drop_all
psql_run -c "CREATE DATABASE ${PREFIX}_fresh;" -c "CREATE DATABASE ${PREFIX}_copy TEMPLATE ${SOURCE_DB};" > /dev/null
run_app "${PREFIX}_fresh" "empty database"
run_app "${PREFIX}_copy" "copy of ${SOURCE_DB}"

if [ -n "$PROD_SCHEMA" ]; then
  psql_run -c "CREATE DATABASE ${PREFIX}_prod;" > /dev/null
  $DOCKER exec -i "$PG_CONTAINER" psql -U "$PG_USER" -d "${PREFIX}_prod" -q < "$PROD_SCHEMA" 2>&1 | tr -d '\0' | grep -i "error" | head -3
  run_app "${PREFIX}_prod" "prod schema from $PROD_SCHEMA"
fi

drop_all
if [ "$FAILED" -eq 0 ]; then echo "OK: migrations pass on every database"; else echo "NOT OK"; fi
exit "$FAILED"
