# Deploying to a Raspberry Pi 5

Running the dashboard on an always-on Pi instead of a laptop. Everything here is
the same `docker compose` stack — no code changes.

Three facts shape the steps below:

- **The app has no authentication.** Every endpoint is open, including writes. So
  it must not go on the public internet. Step 7 (Tailscale) is what makes remote
  access safe, and it is not optional.
- **A Mac on Apple Silicon and a Pi 5 are both `arm64`**, so an image built on
  either runs on the other. All four base images (`node`, `maven`,
  `eclipse-temurin`, `postgres`) publish arm64 builds.
- **Postgres writes will destroy an SD card.** Step 1 is not skippable.

---

## 1. Run from an SSD, not the SD card

Do this first. Postgres plus a daily `pg_dump` is a constant write load, and SD
cards wear out and fail without warning — that is the journal, budget, goals and
planner data gone.

Either option is fine:

- **NVMe via the PCIe connector** (needs an M.2 HAT) — fastest, tidiest.
- **USB 3.0 SSD** — cheaper, still enormously better than an SD card.

Boot from it if you can; at minimum keep Docker's data root (`/var/lib/docker`,
which holds the Postgres volume) on it.

## 2. OS and Docker

Raspberry Pi OS **64-bit** (Bookworm or later), then:

```sh
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER    # log out and back in for this to take effect
```

Docker's service is enabled at boot by default. That plus `restart: unless-stopped`
in the compose file means the stack comes back on its own after a power cut.

Check it took:

```sh
docker run --rm hello-world
```

## 3. Get the code onto the Pi

Push from the Mac first:

```sh
git push
```

Then on the Pi:

```sh
git clone https://github.com/intandstring/personal-dashboard.git
cd personal-dashboard
```

`.env` and `backups/` are gitignored, so no secrets or dumps travel with the
clone — you create those fresh on the Pi in the next step.

## 4. Configure

```sh
cp .env.example .env          # then edit: set a real DB_PASSWORD
docker volume create personal-dashboard-pgdata
```

`.env` also holds **optional** credentials for metadata lookup. Leave them blank
and everything works except the search boxes in the Watchlist and Game Library,
the Discover widget, and the "where to watch" line — all of which answer 503
naming the setting they need:

| Setting | Where to get it |
|---|---|
| `TMDB_API_KEY` | themoviedb.org → Settings → API → API Key (v3 auth). Free for non-commercial use. Also powers the Discover (trending) widget and streaming-provider lookup. |
| `IGDB_CLIENT_ID` / `IGDB_CLIENT_SECRET` | dev.twitch.tv/console/apps → register an application. IGDB authenticates through Twitch; the backend manages the token itself. |
| `TMDB_REGION` | **Not a secret**, optional. Which country's streaming availability the "where to watch" line shows (an ISO code like `US`, `GB`, `DE`). Defaults to `US`. |

The credentials are secrets: they stay server-side and are never sent to the browser.

The volume is declared `external` in the compose file precisely so that
`docker compose down -v` can never delete your data — which also means Compose
will not create it for you. The command above is a one-time step per machine.

Postgres is already bound to `127.0.0.1:5432` in `docker-compose.yml`, so the
database is not reachable from other devices on your network. The app and the
backup job reach it over the compose network; that port mapping only exists for
local development.

## 5. Run it

Two ways. Start with A; move to B when build times annoy you.

### Option A — build on the Pi (simple, self-sufficient)

```sh
docker compose up --build -d
```

First build runs `npm ci` and a Maven package on the Pi: budget **5–15 minutes**.
On a 2GB Pi the Maven step can run out of memory — either raise swap in
`/etc/dphys-swapfile` (1–2GB) and `sudo systemctl restart dphys-swapfile`, or use
Option B.

The upside of A: the Pi can rebuild itself from a `git pull`, with no second
machine involved.

### Option B — build on the Mac, ship through GitHub Container Registry

Better once you have several projects, or if Pi builds are slow. GHCR is free,
including for private images. Because both machines are arm64, a plain
`docker build` on the Mac produces an image the Pi can run.

**One-time, on GitHub:** create a personal access token (classic) with
`write:packages` (for the Mac) and a second with only `read:packages` (for the
Pi). Treat them as passwords.

**On the Mac** — build, tag and push:

```sh
echo "$GHCR_TOKEN" | docker login ghcr.io -u intandstring --password-stdin

docker build -t ghcr.io/intandstring/personal-dashboard:latest .
docker push ghcr.io/intandstring/personal-dashboard:latest
```

> Building on an Intel machine instead? Force the target architecture:
> `docker buildx build --platform linux/arm64 -t ghcr.io/... --push .`

**On the Pi** — log in once, then create a small override so the `app` service
pulls the image instead of building it. Do not commit this file:

```sh
echo "$GHCR_TOKEN" | docker login ghcr.io -u intandstring --password-stdin
```

`docker-compose.pi.yml`:

```yaml
services:
  app:
    image: ghcr.io/intandstring/personal-dashboard:latest
    pull_policy: always
```

Run it:

```sh
docker compose -f docker-compose.yml -f docker-compose.pi.yml pull app
docker compose -f docker-compose.yml -f docker-compose.pi.yml up -d
```

Worth aliasing, since you will type it often:

```sh
alias dash='docker compose -f docker-compose.yml -f docker-compose.pi.yml'
```

Later, a GitHub Actions workflow can build and push to GHCR on every commit to
`main`, reducing the Mac's job to `git push`.

## 6. Move your existing data across

Uses the scripts already in `scripts/` — this carries panes, planner events,
budget entries, links and the widget layout.

```sh
# Mac
scripts/backup.sh                       # -> backups/dashboard-<timestamp>.dump
scp backups/dashboard-<timestamp>.dump pi@raspberrypi.local:~/personal-dashboard/backups/

# Pi
scripts/restore.sh backups/dashboard-<timestamp>.dump
```

`restore.sh` replaces all current data and asks for confirmation first. Both
scripts talk to Postgres through `docker compose exec`, so they are unaffected by
the localhost-only port binding.

## 7. Remote access with Tailscale

This is the step that makes the deployment safe, given the app has no login.

```sh
curl -fsSL https://tailscale.com/install.sh | sh
sudo tailscale up
```

The dashboard is then at `http://<pi-name>:8080` from any device on your tailnet,
anywhere, with nothing exposed to the public internet.

Optional, and nice: serve it over real HTTPS on your `*.ts.net` name —

```sh
tailscale serve --bg 8080
```

Do **not** enable Tailscale Funnel. Funnel publishes to the public internet, which
is exactly what the missing authentication makes unsafe. If you ever want a public
URL, add authentication first (or put Cloudflare Access in front).

## 8. Get backups off the Pi

The `backup` container writes a daily dump to `./backups` on the Pi, keeping the
newest 14 — but that is the same disk as the database, so it does not survive a
drive failure. Pull them to the Mac periodically:

```sh
rsync -av pi@raspberrypi.local:~/personal-dashboard/backups/ ~/pi-dashboard-backups/
```

Worth a monthly restore drill into a throwaway database, so you find out a dump is
good *before* you need it.

## 9. Updating later

Option A (built on the Pi):

```sh
git pull && docker compose up --build -d
```

Option B (GHCR): push a new image from the Mac, then on the Pi:

```sh
git pull    # only needed when compose/migrations changed
dash pull app && dash up -d
```

Flyway applies any new migrations on start, so schema changes need nothing extra.

Occasionally reclaim disk from old image layers:

```sh
docker image prune -f
```

## 10. Running other projects on the same Pi

- **Ports.** This stack owns host `8080`. Give each project its own port, and once
  you have three or more, put a reverse proxy (Caddy is the friendliest) on 80/443
  routing by hostname instead of memorising port numbers.
- **RAM is the real ceiling.** A JVM plus Postgres is comfortably 1GB+. Do not give
  every project its own Postgres container — run one shared Postgres with a
  database per project. Set a `mem_limit` per service so one runaway container
  cannot take the Pi down. Watch with `docker stats`.
- **Namespace volumes.** `personal-dashboard-pgdata`, not `pgdata` — volumes are
  global to the Docker daemon and collisions are ugly. Keep project directories
  distinctly named too, since Compose derives the project name from the folder.
- **Architecture.** Every image needs an arm64 build. Most official images have
  one; a vendor or ML image occasionally will not, and emulation is too slow to be
  worth it.

## Troubleshooting

| Symptom | Cause |
|---|---|
| `no matching manifest for linux/arm64` | Image has no arm64 build — find an alternative or build from source. |
| Maven step killed during build | Out of memory. Raise swap, or use Option B. |
| `password authentication failed` | `.env` missing or changed after the volume was created. The password is baked in at volume creation; recreate the volume or `ALTER USER`. |
| Stack does not return after reboot | `sudo systemctl enable docker`. |
| Dashboard unreachable remotely | `tailscale status` on both devices. |
| `denied` pulling from GHCR | Pi's token needs `read:packages`, and `docker login ghcr.io` must have been run. |
| Title/game search, the Discover widget, or "where to watch" returns 503 | `TMDB_API_KEY` / `IGDB_CLIENT_ID` + `IGDB_CLIENT_SECRET` missing from `.env`, or the stack not recreated since adding them (`docker compose up -d`). The message names the setting. |
| "Where to watch" shows nothing for a title that does stream | It streams outside `TMDB_REGION` (default `US`), or only for rent/buy — the line shows subscription (flat-rate) providers only. Set `TMDB_REGION` to your country's ISO code. |
