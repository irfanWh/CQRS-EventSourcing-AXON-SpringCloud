#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -f .env ]]; then
  echo "Existing private .env preserved."
  exit 0
fi
umask 077
{
  echo "DB_NAME=bankdb"
  echo "DB_USER=tpbank"
  echo "DB_PASSWORD=$(openssl rand -hex 20)"
  echo "PGADMIN_EMAIL=admin@example.com"
  echo "PGADMIN_PASSWORD=$(openssl rand -hex 20)"
} > .env
chmod 600 .env
echo "Private PostgreSQL/PgAdmin credentials generated in .env (mode 600)."
