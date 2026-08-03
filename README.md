# Personal Dashboard

A modular personal dashboard: draggable/resizable widgets for fitness (workout calendar), games (library + now playing), goals (progress bars, checklists + trend charts), a Markdown journal, a budget tracker (income/expense list + category pie), a 3-day weather forecast, a planner (month calendar + a filterable schedule list), a watchlist for films and series with a trending-discovery feed, an IGDB game-discovery feed, and a tagged links list. Layout and data persist in PostgreSQL.

## Stack

- **Backend** — Java 21, Spring Boot 4.1, Spring Data JPA, Flyway, PostgreSQL 16
- **Frontend** — React 18 + TypeScript + Vite, TanStack Query, Tailwind CSS 4, shadcn/ui, react-grid-layout, FullCalendar, Recharts
- **Infra** — Docker Compose (three containers: `postgres` + `app` + `backup`); Spring serves the built React bundle

## Quick start (Docker)

```sh
cp .env.example .env        # then edit DB_PASSWORD
docker compose up --build
```

Open http://localhost:8080 — the Spring container serves both the UI and the API.

### Day-to-day: no terminal needed

Both services use `restart: unless-stopped`, so once the stack has been created the dashboard comes back on its own whenever Docker Desktop starts — just open http://localhost:8080. If you ever stop it by hand it stays stopped; press ▶ on the **personal-dashboard** stack in Docker Desktop's Containers list to bring it back (that respects the Postgres healthcheck, so `app` waits for the database).

The play button does **not** rebuild the image. After changing code, run `docker compose up --build` once to pick it up.

### Data durability

Postgres data lives in the **external** volume `personal-dashboard-pgdata` (create it once with `docker volume create personal-dashboard-pgdata` on a new machine). Because it's external, `docker compose down -v` will **not** delete it — data survives restarts, rebuilds, and accidental `-v`.

**The only way to lose data now is deliberately**: `docker volume rm personal-dashboard-pgdata` while the stack is down (or a disk failure — which is what backups are for).

**Backups are automatic.** The `backup` container dumps the database to `backups/auto-<timestamp>.dump` daily whenever the stack is running, keeping the newest 14 — so a bad bulk edit or accidental delete is at most a `scripts/restore.sh` away from yesterday's state. Manual dumps on top (before something risky) and restore (see [scripts/README.md](scripts/README.md)):

```sh
scripts/backup.sh                                # on-demand: backups/dashboard-<timestamp>.dump
scripts/restore.sh backups/<any-dump>.dump       # replaces current data (asks first)
```

The dumps live on the same disk as the database — copy `backups/` off-machine occasionally for disk-failure protection.

**Running it on a Raspberry Pi** (or any always-on box): see [DEPLOY.md](DEPLOY.md) — the same compose stack, plus how to ship images from an Apple Silicon Mac via GHCR and how to reach it safely over Tailscale.

## Local development

Run Postgres (the compose service works fine):

```sh
docker compose up -d postgres
```

Backend (http://localhost:8080, profile `local` reads `DB_*` env vars or defaults):

```sh
cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Frontend (http://localhost:5173, proxies `/api` to :8080):

```sh
cd frontend && npm install && npm run dev
```

### Tests

```sh
cd backend && ./mvnw test          # controller slice tests + Flyway migration test (needs Docker)
cd frontend && npm run build       # typecheck + production build
```

## Architecture

```
backend/
  src/main/java/com/dashboard/
    core/            shared: layout API, error handling, lookup-table support
    modules/
      fitness/       workout entity/service/controller  (/api/fitness/workouts)
      games/         game tracking                      (/api/games)
      goals/         goals + progress log               (/api/goals)
      journal/       Markdown entries                   (/api/journal/entries)
      budget/        income/expense tracking            (/api/budget)
      weather/       Open-Meteo forecast proxy          (/api/weather)
      planner/       events + today schedule            (/api/planner)
      links/         tagged bookmarks                   (/api/links, /api/tags)
      watching/      films + series, TMDB lookup        (/api/watching)
  src/main/resources/db/migration/   Flyway: V1__core_init.sql, V2__fitness_init.sql, …
frontend/
  src/api/           fetch client, TanStack Query hooks, types mirroring backend DTOs
  src/widgets/       one file per widget + widgetRegistry.ts
  src/components/    dashboard shell (WidgetChrome, AddWidgetPicker, PaneTabs, PaneDialog,
                     JumpToWidgetPicker, ThemeToggle, ui/)
  src/pages/         DashboardPage (react-grid-layout, debounced layout persistence)
scripts/             database backup/restore (see scripts/README.md)
```

Principles: feature modules are isolated (`core` is the only shared package); all schema changes go through Flyway (`V<n>__<module>_<desc>.sql`, never edit an applied migration); DTOs at the API boundary only; every endpoint has a mirrored TypeScript type and query hook.

**Widgets live on panes.** A pane is a page of the dashboard; panes are user-created (add with the `+` in the tab strip, rename or delete from each tab's menu — the app always keeps at least one). Each widget lives on exactly **one** pane: `dashboard_layout` still holds one row per widget (`widget_key` UNIQUE) but now carries a `pane_id`, and "Add widget" only offers widgets that aren't placed anywhere. A widget's header has a **Move to pane** control; the top bar's **Jump to widget** dropdown lists every deployed widget grouped by pane and flips to the one holding it. Deleting a pane returns its widgets to the Add-widget pool (the `pane_id` FK is `ON DELETE CASCADE`, so their rows go with the pane). Panes are core dashboard config (`/api/panes`, `com.dashboard.core.layout`), and the migration that introduced them seeds a single "Dashboard" pane so every pre-existing widget keeps its place. The active pane is remembered per browser in `localStorage`.

**Dropdown values live in the database.** Workout types, game platforms, and the game/goal statuses are lookup tables (`workout_type`, `game_platform`, `game_status`, `goal_status`) holding the code, display label, sort order, default flag, and icon name. Domain tables reference them by foreign key, the API rejects unknown codes with a 400, and the UI builds every dropdown from `/api/…` rather than a hardcoded list — so adding an option is an `INSERT` in a new migration, with no Java or TypeScript to touch.

**A game's end date follows its status.** `game_status.end_date_label` names the end date a status carries — "Finished" for FINISHED, "Dropped" for DROPPED — and is NULL for statuses that have none. The Add/Edit dialog shows the date field only when the selected status names one and labels it accordingly, and the API rejects an end date on any other status with a 400. Giving a new status an end date is an `UPDATE` on that column, not a code change.

**Goals can hold a checklist.** Expand a goal to add steps (`goal_subtask`). Once a goal has at least one step its progress is *derived* — the share of steps ticked off, scaled to the goal's own target, so a 24-book goal with 2 of 3 steps done reads 16/24. Direct progress logging is refused with a 400 while steps exist (and the widget hides the button), which is what keeps the bar and the boxes from ever disagreeing. Because that refusal is the *only* way a checklist goal could log anything, the checklist itself feeds the trend: any change that actually moves the derived value writes a `goal_progress` point noted `N of M subtasks done`. That means rescales (adding or removing a step) and un-ticks too — the chart is allowed to go down, since the goal did. An edit that leaves the number where it was, like renaming a step, logs nothing, so the history never fills with flat duplicates. Delete every step and the goal goes back to manual tracking with its last value intact.

**The budget is a month at a time.** Entries carry a category from the `budget_category` lookup, whose rows own the rules: `is_income` decides whether an amount adds or spends (amounts are always stored positive), and `color` names the pie's palette slot for that category — a CSS variable pair validated for colour-vision safety and contrast on both themes, so adding a category is an `INSERT` naming a free slot. The widget toggles between the entry list and an expenses-by-category donut; past six slices the tail folds into a neutral "Other".

**Planning is two widgets over one module.** The Planner is a month calendar (FullCalendar, like fitness): "+ New event" in its toolbar adds, clicking a chip edits, dragging a chip moves it; the Schedule widget is the same data as a list. It reads the whole calendar (`GET /api/planner/events` with no bounds — the range params are both-or-neither, and half a range is a 400) and lists it from today onwards, grouped by day. Past days are dropped rather than dimmed, so the list always opens on what's next; a multi-day event already under way still counts as current and files under today, since its start date has gone. Category chips filter it: selecting several *widens* the view, because an event has exactly one category — the opposite of the links tag filter, where a link has many and selecting several narrows. Today's group keeps the "now" divider — all-day items pinned first, then timed rows around a line that dims what's already passed. (Renamed from "Today"; `V20` carries the persisted `widget_key` over so the placement survives.) Events are single-day: an **All day** checkbox (default on) disables and clears the time fields, otherwise a timed event takes a start and optional end as **24-hour text** (`14:30`; the native time picker was dropped because its AM/PM invited backwards ranges). All-day stores null times; an end needs a start and must follow it, enforced in the dialog, the service, and a DB check. No recurrence yet. Categories live in the `planner_category` lookup and own their color: a named slot in the shared `--palette-*` variable pairs (`src/lib/palette.ts`), the same validated set the budget pie uses — chips render as solid fills of that color with per-slot ink measured for contrast, so color follows the entity and a new category is an `INSERT` naming a free slot.

**Tracking what you're watching.** The Watchlist holds films and series in one list — each carries a status, an optional 1–10 rating, dates, and notes, exactly like the game library, and reuses its rule that only a status naming an end date may hold one (`watch_status.end_date_label`). Typing a title into the search box fills the rest from TMDB: year, poster, synopsis, community rating, and for a series its season count **and each season's episode count**. **Only a series carries episode progress** — the dialog hides the fields for a film, the API refuses them, and a DB check constraint backs both up. A series you're **Watching** gets a `+1 ep` button — in the list and in the **Now Watching** widget, which mirrors Now Playing for games: a read-only panel of everything marked Watching, with no Add button, since things arrive there by being marked Watching elsewhere. Both buttons share one implementation (`src/lib/watchProgress.ts`), so the rule cannot drift between them; because we keep the per-season episode counts (stored as a `season_episode_counts` JSONB map — the schema's first JSON column), the list can show `E5 of 10` and `+1` rolls into the next season when the current one ends. At the last episode of the last known season the button disables, and the item is **auto-set to Finished with today's date — but only when TMDB says the series has actually ended** (`series_ended`, read from the same `/tv/{id}` call). Season counts reflect what has *aired*, so a returning series reaching its latest episode is caught up, not finished: Severance reports three seasons and "Returning Series", and auto-filing it away would bury a show still in progress. With counts unknown (a hand-typed show) `+1` just bumps the episode and nothing is decided for you. Titles added from search can't be added twice (a partial unique index on `(media_type, tmdb_id)`), while any number of hand-typed rows can coexist. Opening a saved title also fetches **where it streams** — TMDB's JustWatch provider list for the configured `TMDB_REGION` (default `US`), looked up live and cached rather than stored, since availability moves. The Game Library gained the same treatment from [IGDB](https://api-docs.igdb.com/): search fills title, cover, release date, **critic rating and developer**, pre-selects a platform via `game_platform.igdb_slug`, and pulls a **time-to-beat** from IGDB's separate endpoint (fetched only for the game you pick) — so teaching it a new console stays an `INSERT`.

**Finding something new.** A **Discover** widget covers TMDB in two dimensions, both as tabs: the feed (**Trending** this week, or **Top rated** all-time) and the media type (**All**, **Films**, **Series**). Each result is one click from your watchlist; a title already on it shows "On list" instead. Two upstream quirks shape this: top rated has *no* combined endpoint, so "All" is two calls the backend merges by score (which is why that one page is denser than the others — capping it would silently hide titles that appear on no page at all); and top-rated rows arrive with **no `media_type` field** at all, unlike trending, so the type is supplied from whichever endpoint was called — without that every row would be discarded as if it were a person.

**Both discovery widgets page, up to five pages.** They pay for it differently, and deliberately so. TMDB's rate limit is generous, so Discover asks for the page you're on. IGDB's free tier allows four requests a second, so Playing Next fetches **every page in one call** and the service slices it — paging back and forth then costs nothing, and the page count reflects what actually came back rather than always promising five (a narrow Top-rated window honestly reports four). Changing a feed, media type or platform filter resets to page one, since page four of one question has nothing to do with page four of another.

Its games counterpart is **Playing Next**, three IGDB feeds as tabs — **Upcoming** (released from now on, soonest first), **Top rated** (best-reviewed of the last six months, with a minimum review count so one glowing score can't top the list) and **Popular** (most-viewed on IGDB right now) — each one click from your backlog, showing "In library" for games you already have. Deliberately two widgets rather than one toggle, so a pane can carry either alone. Both need their upstream's credentials and degrade to a 503 message without them.

**Playing Next filters by platform.** The chips come from the `game_platform` lookup, and the selection is a per-browser preference (`localStorage`, like the weather widget's city) rather than a table — it says what *you* can play on, not something about the data. Nothing selected means no filter; an empty grid is a worse answer to "show me everything" than the whole list. Filtering is **any-of**, so a game on both a console and PC still appears — what matters is whether you can play it, not whether it's exclusive — and picking only consoles is also what drops **mobile-only** games, since they match none of them. One subtlety worth keeping: with a filter on, a hit's platform resolves against *your selection* first rather than plain display order, because PC sorts first and a PC+Switch game would otherwise be added to your library as PC — the very platform you filtered out.

Two more wrinkles. **Popular costs two calls**: IGDB keeps popularity on its own endpoint returning bare game ids, and it returns the games themselves in *id* order, so the client restores the popularity order itself. And the feeds filter on **`game_type = 0`** ("main game", excluding DLC and bundles) — *not* the older `category` field IGDB retired, whose sharp edge is that filtering on it doesn't error, it silently matches nothing and the feed comes back empty. Each feed is cached server-side for 6 hours, which is what keeps a dashboard left open all day inside IGDB's 4 requests/second free tier.

**Links are tagged bookmarks.** Each link is a name, the URL, and an optional one-line description, and carries any number of **freeform tags**: type a name in the form and a new tag is created, an existing one reused — matched **case-insensitively**, so "Design" and "design" are one tag. A tag owns its color, auto-assigned from the shared `--palette-*` slots (the same validated set the budget pie and planner chips use) as it is created, so chips stay consistent everywhere. The tag bar above the list filters it: clicking several tags **narrows** to links carrying all of them. Tags are never auto-deleted (a tag keeps its color and stays reusable), so the filter bar is built from tags actually in use while the form's autocomplete offers the full set. **A stored URL is always `http(s)`** — a bare `example.com` is saved as `https://example.com`, and anything that isn't a real web address is refused with a 400, so a link can never smuggle a `javascript:` scheme into the anchor the widget renders (which also opens with `target="_blank" rel="noopener noreferrer"`).

**External APIs go through the backend.** The weather widget shows a 3-day forecast (today + 2, °C) fed by [Open-Meteo](https://open-meteo.com), but the browser only ever calls `/api/weather/…` — the `weather` module proxies the upstream with Spring's `RestClient`, caches forecasts server-side for 15 minutes (every open browser shares one upstream call per city), and maps upstream failures to a 502 in the standard error JSON (`UpstreamException`). Open-Meteo needs no API key; TMDB and IGDB do, and they follow the same pattern with three additions. **The credentials never reach the browser** — they live in `.env`, are read as configuration, and are only ever sent upstream. **They are optional**: a blank credential makes just that search endpoint answer **503** (`NotConfiguredException`) with a message naming the setting to add, while every other endpoint, including all the CRUD, works untouched — so a dashboard with no keys is fully usable, only hand-typed. And IGDB authenticates through Twitch, so `IgdbTokenProvider` fetches a client-credentials token, caches it, and refreshes it a few minutes before its ~60-day expiry, which is what lets a Pi run for months without a restart; a 401 on an unexpired token buys exactly one refresh-and-retry.

**One thing does not go through the backend: artwork.** Posters and covers load in the browser straight from `image.tmdb.org` and `images.igdb.com`. The database stores an image *id*, never a URL (`src/lib/artwork.ts` builds it), so a list thumbnail doesn't download a dialog-sized image. No credential is involved in an image request, and proxying binaries through Spring would buy nothing. It is also the first module with **no database tables** — nothing to persist, so no Flyway migration. The chosen city is a per-browser preference in `localStorage`; pick it once via the widget's city search (Open-Meteo geocoding, also proxied).

**The journal takes Markdown.** Entries are a stream of timestamped notes, newest first — write as many a day as you like. The body is stored exactly as typed and rendered on the client with `react-markdown` + GFM, so headings, lists, task boxes, tables, quotes, code and links all work. Raw HTML is deliberately *not* enabled: an entry can only ever produce the elements Markdown names, so pasting a `<script>` tag stores and displays it as text. `⌘↵` (`Ctrl+↵` off macOS) saves; deleting asks first, since entries are writing rather than data.

**Widgets respond to their own width.** Because every widget is resized independently on the grid, layout uses CSS container queries (`@container` + `@xl:`) rather than screen breakpoints. The Game Library table shows all seven columns when it has room and, below 36rem, keeps Title and Status while folding platform, date, hours and rating into a line under the title — so a narrow widget loses space, not information.

**Game Library columns are resizable.** In the seven-column view, each column's leading edge carries a visible grip — drag it and the divider follows the cursor (Title flexes, so the leading edge is the boundary that actually moves). Arrow keys move a focused divider the same way (left widens, shift for larger steps) and double-click resets that column. Title is intentionally not resizable: it absorbs whatever the others leave — down to a 120px floor — so widths always add up. Sizes persist in `localStorage` (per browser, unlike the grid layout, which lives in Postgres).

**Adding a widget:** see [ADDING_A_WIDGET.md](ADDING_A_WIDGET.md) — one backend package, one migration, one component, one registry entry.
