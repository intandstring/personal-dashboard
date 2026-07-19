# Scripts

Database backup and restore for the dashboard's Postgres. Both scripts run against the **running** compose stack (`docker compose up -d` first) and read credentials from the container's own environment, so no local Postgres tools or `.env` sourcing needed.

## backup.sh

```sh
scripts/backup.sh
```

Dumps the whole database with `pg_dump -Fc` (Postgres custom format, compressed) to `backups/dashboard-<timestamp>.dump`. Safe to run anytime — it's read-only and doesn't interrupt the app. The `backups/` folder is gitignored; copy dumps somewhere off-machine (cloud drive, second disk) if you want protection against disk failure.

## restore.sh

```sh
scripts/restore.sh backups/dashboard-20260719-144707.dump
```

Restores a dump created by `backup.sh` using `pg_restore --clean --if-exists`: existing tables are dropped and recreated from the dump, **replacing all current data** (widget layout included). It prompts for confirmation before doing anything.

Typical uses: rolling back after a bad bulk edit, or moving your data to a new machine (create the volume, `docker compose up -d`, then restore).
