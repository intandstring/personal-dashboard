# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

A modular personal dashboard built in phases (see the implementation plan): Spring Boot + PostgreSQL backend, React frontend with a widget registry, packaged as two Docker containers (postgres + app). Spring Boot serves the built React bundle as static resources.

## Stack (fixed decisions — do not substitute)

- **Backend:** Java 21, Spring Boot 4.x, Spring Data JPA, Spring Web MVC, Maven (wrapper: `./mvnw`). Note the Boot 4 modular naming: `spring-boot-starter-webmvc`, `spring-boot-starter-flyway`, per-module test starters (`spring-boot-starter-webmvc-test`), and `@WebMvcTest` lives in `org.springframework.boot.webmvc.test.autoconfigure`.
- **Lombok** for accessor/constructor boilerplate (compile-time only — declared in `annotationProcessorPaths` and excluded from the repackaged jar). See the Lombok convention below for which annotations are allowed where.
- **Database:** PostgreSQL 16; **all** schema changes go through Flyway — never modify schema outside Flyway
- **Frontend:** React 18 + TypeScript + Vite, TanStack Query, Tailwind CSS, shadcn/ui, react-grid-layout, FullCalendar (React), Recharts
- **Infra:** Docker Compose (`postgres` + `app`); multi-stage Dockerfile builds the frontend and copies `dist/` into Spring's static resources. Postgres data is in the **external** volume `personal-dashboard-pgdata` (immune to `docker compose down -v`; created once via `docker volume create`). The only way to lose data is deliberately: `docker volume rm personal-dashboard-pgdata`.
- **API style:** REST, JSON, DTOs separate from entities

## Commands

- **Backend (from `backend/`):** `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` — run locally against Postgres; `./mvnw test` — run tests; `./mvnw test -Dtest=ClassName` — single test class
- **Frontend (from `frontend/`):** `npm run dev` — Vite dev server on :5173 with `/api` proxy to :8080; `npm run build` — production build; `npm run lint`
- **Full stack:** `docker compose up --build` — postgres + app; app serves the React bundle and the API. DB credentials come from `.env` (never committed).
- **Backups:** automatic — the `backup` compose service dumps daily to `backups/auto-*.dump` (newest 14 kept) whenever the stack runs. `scripts/backup.sh` for on-demand dumps, `scripts/restore.sh <dump>` to restore (destructive, prompts first) — see `scripts/README.md`.

## Architecture principles

1. **Module isolation:** Each feature module (fitness, games, goals) is its own Spring package `com.dashboard.modules.<name>` containing controller, service, repository, entities, DTOs. No cross-module imports except through the shared `core` package.
2. **Flyway namespacing:** Migrations named `V<n>__<module>_<description>.sql` (e.g. `V2__fitness_init.sql`), one module per migration file, in `backend/src/main/resources/db/migration`. Never edit an applied migration — always add a new versioned file. (The V1–V4 set was consolidated once, pre-deployment, while the database was disposable; that licence is gone now that data is real.)
3. **Widget registry:** Frontend widgets are self-contained components registered in `frontend/src/widgets/widgetRegistry.ts`. Adding a widget = one component file + one registry entry. Dashboard layout (positions, sizes, enabled state) persists to the backend via `/api/layout`. Widgets are organized into **panes** (user-created pages, `/api/panes`): each `dashboard_layout` row carries a `pane_id`, `widget_key` stays UNIQUE so a widget lives on exactly one pane, and deleting a pane cascades its rows away (the widgets return to the Add-widget pool). Panes are core config (`com.dashboard.core.layout`, not a feature module).
4. **Typed contracts:** TypeScript interfaces in `frontend/src/api/types/` mirror backend DTOs exactly. Every new endpoint gets a matching TypeScript type and TanStack Query hook in `frontend/src/api/`.
5. **Enums live in the database, not in code.** Every closed set of values (workout type, game platform, game status, goal status) is a lookup table — `code` PK plus `label`, `sort_order`, `is_default`, and optional display columns like `icon`. Domain tables reference them by foreign key, services reject unknown codes with `BadRequestException` (400), and the frontend fetches them via `/api/fitness/workout-types`, `/api/games/platforms`, `/api/games/statuses`, `/api/goals/statuses`. **Do not add Java enums or hardcoded TS unions for these** — adding a value is an `INSERT` (in a new migration), not a code change.
   - Two things stay in code by necessity: `frontend/src/widgets/lookupIcons.ts` maps an `icon` name to a lucide component (importing all of lucide would bloat the bundle), and badge colour classes in `GameLibraryWidget` (Tailwind only emits classes it can see in source). Both fall back gracefully for unknown codes.
   - Lookup tables can own **rules**, not just values: `game_status.end_date_label` decides which statuses have an end date and what it is called, so the form field and the server-side validation both read it rather than hardcoding `FINISHED`/`DROPPED`. Prefer this to branching on codes when a rule applies per-row.
   - Codes the app branches on are named constants (`GameStatus.PLAYING`, `STATUS_ACTIVE`) — deleting those rows needs a code change; other rows are free to come and go.

6. **Widgets adapt to their own width, not the screen's.** Widgets are resized independently on the grid, so viewport breakpoints (`sm:`, `md:`) tell a widget nothing useful. Mark the box that should respond with `@container` and use container variants (`@xl:table-cell`) — see the Game Library table, which drops columns below 36rem and folds them into a line under the title rather than scrolling sideways. When a table also uses `table-fixed`, pick the breakpoint from the sum of the column widths plus room for the flexible column: fixed columns do not compress to their content the way auto layout does, so a breakpoint tuned for `auto` will starve the flexible column.

## Conventions

- DTOs only at the API boundary; JPA entities are never serialized directly
- Spring profiles: `local` (Vite dev server + proxy) and `docker`
- **Lombok, narrowly.** Entities get `@Getter` and `@NoArgsConstructor(access = AccessLevel.PROTECTED)` (the constructor JPA requires). **Never `@Data`, `@EqualsAndHashCode`, `@ToString` or `@Setter` on an entity** — they touch every field, which drags lazy associations into loading and makes identity depend on mutable state. State-changing constructors and `update(...)` methods stay hand-written, so what an entity lets you mutate is a deliberate, readable list; `@AllArgsConstructor` is not used (it would expose `id` and make argument order silently positional). Beans use `@RequiredArgsConstructor`, except the seven with a `@Value`/`Clock` test seam (`GameService`, `WatchingService`, `WeatherService`, `IgdbClient`, `IgdbTokenProvider`, `TmdbClient`, `OpenMeteoClient`) which keep their explicit dual constructors. DTOs and requests are records — Lombok does not apply.
- Commit at the end of each phase with message `Phase N: <summary>`

## Design language

- **Optional dates are never prefilled — an unset optional date reads as blank.** A bare `<input type="date">` renders *today's* date when empty in some browsers, which looks like a value the user chose. So optional date fields use `components/OptionalDateField.tsx`: unset, it shows an "Add …" button; the date input appears only once the user opts in, with a clear (×) to unset it again. Required dates with a sensible default (a new planner event's start date defaulting to today) are fine as plain inputs — this rule is about *optional* fields that should read as empty. More generally: never show a default the user didn't pick as if they picked it.
