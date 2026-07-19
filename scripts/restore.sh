#!/usr/bin/env bash
# Restore a backup created by scripts/backup.sh into the running postgres
# container. Replaces current data: existing tables are dropped and recreated
# from the dump.
#
# Usage: scripts/restore.sh backups/dashboard-YYYYmmdd-HHMMSS.dump
set -euo pipefail
cd "$(dirname "$0")/.."

if [ $# -ne 1 ] || [ ! -f "$1" ]; then
  echo "Usage: $0 <backup-file.dump>" >&2
  exit 1
fi

read -r -p "This replaces ALL current dashboard data with '$1'. Continue? [y/N] " answer
case "$answer" in
  [yY]*) ;;
  *) echo "Aborted."; exit 1 ;;
esac

docker compose exec -T postgres sh -c \
  'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists' < "$1"

echo "Restore complete."
