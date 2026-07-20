# Scripts

Database backup and restore for the dashboard's Postgres. All of these run against the **running** compose stack (`docker compose up -d` first) and read credentials from the container's own environment, so no local Postgres tools or `.env` sourcing needed.

## Automated backups (backup-loop.sh)

The compose stack includes a `backup` service that runs `backup-loop.sh` **inside a container** — you never invoke this script yourself. Whenever the stack is up it dumps the database to `backups/auto-<timestamp>.dump` once every 24 hours and keeps the newest **14** automated dumps, so roughly two weeks of daily history. Manual `dashboard-*.dump` files are never pruned.

There is no fixed clock time: the loop checks hourly and dumps when the newest `auto-*.dump` is older than 24 h, so a laptop that was asleep "at the scheduled time" just gets its dump on the next check after wake. The first dump happens immediately when the stack first starts with no `auto-*.dump` present.

Interval and retention are overridable per-service in `docker-compose.yml` via `BACKUP_INTERVAL_HOURS` and `BACKUP_KEEP` (defaults 24 and 14).

Check on it with:

```sh
docker compose logs backup      # each line names the dump it wrote
ls -lt backups/                 # newest first
```

**What this does and doesn't protect:** automated dumps guard against bad data — a botched bulk edit, an accidental delete, a bad migration — because you can restore yesterday's state. They live on the **same disk** as the database, so for disk-failure protection copy `backups/` somewhere off-machine (cloud drive, second disk) now and then, or point the bind mount at a cloud-synced folder.

## backup.sh

```sh
scripts/backup.sh
```

A manual, on-demand dump — e.g. right before a risky bulk edit, on top of the daily automated ones. Dumps the whole database with `pg_dump -Fc` (Postgres custom format, compressed) to `backups/dashboard-<timestamp>.dump`. Safe to run anytime — it's read-only and doesn't interrupt the app. The `backups/` folder is gitignored.

## restore.sh

```sh
scripts/restore.sh backups/dashboard-20260719-144707.dump
```

Restores any dump from `backups/` (manual or automated) using `pg_restore --clean --if-exists`: existing tables are dropped and recreated from the dump, **replacing all current data** (widget layout included). It prompts for confirmation before doing anything.

Typical uses: rolling back after a bad bulk edit, or moving your data to a new machine (create the volume, `docker compose up -d`, then restore).
