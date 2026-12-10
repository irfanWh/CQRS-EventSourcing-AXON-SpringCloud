#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
bash scripts/setup-local-env.sh

if [[ -z "${JAVA_HOME:-}" && "$(uname -s)" == "Darwin" ]]; then
  export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
fi

# This demo uses a separate PostgreSQL read model; the earlier JPA Event Store
# from steps 4-6 is deliberately not imported to Axon Server.
set -a
source .env
set +a

docker compose up -d --wait --wait-timeout 240

if [[ "$(docker exec cqrs-banking-tp-postgres-1 psql -U "$DB_USER" -d postgres -tAc \
  "SELECT count(*) FROM pg_database WHERE datname='bankdb_axon';" | tr -d '[:space:]')" == "0" ]]; then
  docker exec cqrs-banking-tp-postgres-1 psql -U "$DB_USER" -d postgres \
    -c 'CREATE DATABASE bankdb_axon;'
fi

export DB_NAME=bankdb_axon
echo "Local Axon Server: http://127.0.0.1:8025/ (gRPC localhost:8124)"
echo "Swagger UI:        http://127.0.0.1:8080/swagger-ui/index.html"
echo "Real-time SSE:     http://127.0.0.1:8080/stream-demo.html"
echo "Running Spring Boot with PostgreSQL projections and Axon Server events."
mvn -B -ntp spring-boot:run -Dspring-boot.run.profiles=postgres,axonserver
