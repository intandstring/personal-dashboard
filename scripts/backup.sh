#!/usr/bin/env bash
# Dump the dashboard database to backups/dashboard-<timestamp>.dump
# (Postgres custom format — restore with scripts/restore.sh).
set -euo pipefail
cd "$(dirname "$0")/.."

mkdir -p backups
out="backups/dashboard-$(date +%Y%m%d-%H%M%S).dump"

docker compose exec -T postgres sh -c \
  'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$out"

echo "Backup written to $out ($(du -h "$out" | cut -f1))"
