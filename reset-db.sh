#!/bin/bash
# Recreates an EMPTY database. Needed once after upgrading from the first version of the project,
# because the schema changed in ways Hibernate's "update" mode cannot apply to existing tables
# (new NOT NULL columns, nullable e-mail, new enum values, longer columns).
# ALL DATA IS DELETED. Re-import the report afterwards (Admin > Import).
set -e
cd "$(dirname "${BASH_SOURCE[0]}")"
read -p "This deletes ALL database content. Type YES to continue: " ok
[ "$ok" = "YES" ] || { echo "Cancelled."; exit 1; }
if command -v docker >/dev/null 2>&1 && docker ps -a --format '{{.Names}}' | grep -q '^iatech-postgres$'; then
  docker compose down -v
  docker compose up -d db
  echo "Database volume recreated. Start the application with ./start.sh"
else
  echo "No docker container found. For a local PostgreSQL run:"
  echo "  psql -U postgres -d iatech_core -c 'DROP SCHEMA public CASCADE; CREATE SCHEMA public;'"
fi
