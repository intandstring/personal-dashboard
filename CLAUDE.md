# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

A modular personal dashboard built in phases (see the implementation plan): Spring Boot + PostgreSQL backend, React frontend with a widget registry, packaged as two Docker containers (postgres + app). Spring Boot serves the built React bundle as static resources.

## Stack (fixed decisions — do not substitute)

- **Backend:** Java 21, Spring Boot 4.x, Spring Data JPA, Spring Web MVC, Maven (wrapper: `./mvnw`). Note the Boot 4 modular naming: `spring-boot-starter-webmvc`, `spring-boot-starter-flyway`, per-module test starters (`spring-boot-starter-webmvc-test`), and `@WebMvcTest` lives in `org.springframework.boot.webmvc.test.autoconfigure`.
- **Database:** PostgreSQL 16; **all** schema changes go through Flyway — never modify schema outside Flyway
- **Frontend:** React 18 + TypeScript + Vite, TanStack Query, Tailwind CSS, shadcn/ui, react-grid-layout, FullCalendar (React), Recharts
- **Infra:** Docker Compose (`postgres` + `app`); multi-stage Dockerfile builds the frontend and copies `dist/` into Spring's static resources. Postgres data is in the **external** volume `personal-dashboard-pgdata` (immune to `docker compose down -v`; created once via `docker volume create`). The only way to lose data is deliberately: `docker volume rm personal-dashboard-pgdata`.
- **API style:** REST, JSON, DTOs separate from entities

## Commands

- **Backend (from `backend/`):** `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` — run locally against Postgres; `./mvnw test` — run tests; `./mvnw test -Dtest=ClassName` — single test class
- **Frontend (from `frontend/`):** `npm run dev` — Vite dev server on :5173 with `/api` proxy to :8080; `npm run build` — production build; `npm run lint`
- **Full stack:** `docker compose up --build` — postgres + app; app serves the React bundle and the API. DB credentials come from `.env` (never committed).
- **Backups:** `scripts/backup.sh` (pg_dump to `backups/`, gitignored) and `scripts/restore.sh <dump>` (destructive, prompts first) — see `scripts/README.md`.

## Architecture principles

1. **Module isolation:** Each feature module (fitness, games, goals) is its own Spring package `com.dashboard.modules.<name>` containing controller, service, repository, entities, DTOs. No cross-module imports except through the shared `core` package.
2. **Flyway namespacing:** Migrations named `V<n>__<module>_<description>.sql` (e.g. `V2__fitness_init.sql`), one module per migration file, in `backend/src/main/resources/db/migration`. Never edit an applied migration — always add a new versioned file.
3. **Widget registry:** Frontend widgets are self-contained components registered in `frontend/src/widgets/widgetRegistry.ts`. Adding a widget = one component file + one registry entry. Dashboard layout (positions, sizes, enabled state) persists to the backend via `/api/layout`.
4. **Typed contracts:** TypeScript interfaces in `frontend/src/api/types/` mirror backend DTOs exactly. Every new endpoint gets a matching TypeScript type and TanStack Query hook in `frontend/src/api/`.

## Conventions

- DTOs only at the API boundary; JPA entities are never serialized directly
- Spring profiles: `local` (Vite dev server + proxy) and `docker`
- Commit at the end of each phase with message `Phase N: <summary>`
