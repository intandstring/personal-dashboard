#!/usr/bin/env bash
# Runs INSIDE the backup container (see docker-compose.yml). Once every
# INTERVAL_HOURS it dumps the database to /backups/auto-<timestamp>.dump and
# keeps the newest KEEP automated dumps. Manual dumps (dashboard-*.dump from
# scripts/backup.sh) are never touched.
#
# The schedule is "dump when the newest auto dump is older than the interval,
# checked hourly" rather than a fixed clock time: if the machine was asleep at
# the scheduled moment, the dump simply happens on the next check after wake.
set -euo pipefail

INTERVAL_HOURS="${BACKUP_INTERVAL_HOURS:-24}"
KEEP="${BACKUP_KEEP:-14}"

# Let `docker compose stop` end the container promptly instead of waiting out
# the sleep (sleep runs in the background so the trap fires immediately).
trap 'exit 0' TERM INT

while true; do
  newest=$(ls -t /backups/auto-*.dump 2>/dev/null | head -n 1 || true)
  if [ -z "$newest" ] ||
     [ $(( $(date +%s) - $(stat -c %Y "$newest") )) -ge $(( INTERVAL_HOURS * 3600 )) ]; then
    ts=$(date +%Y%m%d-%H%M%S)
    tmp="/backups/.auto-$ts.partial"
    # Dump to a hidden .partial first so a half-written file can never be
    # mistaken for a good backup; mv is atomic within the same directory.
    if pg_dump -Fc -f "$tmp"; then
      mv "$tmp" "/backups/auto-$ts.dump"
      echo "wrote auto-$ts.dump ($(du -h "/backups/auto-$ts.dump" | cut -f1))"
      ls -t /backups/auto-*.dump | tail -n +"$((KEEP + 1))" | xargs -r rm -f --
    else
      rm -f "$tmp"
      echo "pg_dump failed; will retry on the next check" >&2
    fi
  fi
  sleep 3600 &
  wait $!
done
