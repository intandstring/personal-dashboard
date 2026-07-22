# Adding a widget

Every widget is a vertical slice: a backend module, a Flyway migration, typed API contracts, a React component, and one registry entry. Nothing in `core` (backend) or the dashboard shell (frontend) changes. The fitness module is the worked example throughout — copy it.

## 1. Backend module

Create a package `com.dashboard.modules.<name>` (example: `backend/src/main/java/com/dashboard/modules/fitness/`) containing:

| File | Role | Fitness example |
|---|---|---|
| Entity | JPA entity, never serialized | `Workout.java` |
| Repository | Spring Data interface | `WorkoutRepository.java` |
| Request record | Input DTO with Bean Validation | `WorkoutRequest.java` |
| Response record | Output DTO with a `from(entity)` factory | `WorkoutDto.java` |
| Service | Transactional logic; throws `NotFoundException` from `core.error` | `WorkoutService.java` |
| Controller | REST endpoints under `/api/<name>/…` | `WorkoutController.java` |

Rules:
- No imports from other modules — only `com.dashboard.core.*`.
- DTOs only at the API boundary; controllers never return entities.
- Errors: throw `NotFoundException` (or add module exceptions to `core/error` + `GlobalExceptionHandler`); the advice turns them into consistent error JSON.

## 2. Flyway migration

Add `backend/src/main/resources/db/migration/V<next>__<name>_<description>.sql` — one module per file, e.g. `V2__fitness_init.sql`. Never edit an applied migration; schema changes always get a new versioned file.

Run `./mvnw test -Dtest=FlywayMigrationTest` and bump its expected migration count.

Modules that persist nothing skip this step entirely — the `weather` module (a proxy over Open-Meteo, no entity/repository) is the worked example, including how external calls are wrapped (`RestClient` + `UpstreamException` → 502) and cached in the service.

Upstreams needing a **credential** add one rule: read it from configuration (never hardcode, never send it to the browser) and raise `NotConfiguredException` → 503 when it is blank, so the app still starts and every other endpoint keeps working. `watching` (`TmdbClient`, a plain API key) is the worked example; `games` (`IgdbClient` + `IgdbTokenProvider`) is the one behind OAuth, where the token is cached and refreshed ahead of expiry.

## 3. Typed contract + hooks

- `frontend/src/api/types/<name>.ts` — interfaces mirroring the backend DTOs field-for-field (see `types/fitness.ts`).
- `frontend/src/api/<name>.ts` — TanStack Query hooks (`useQuery` for reads, `useMutation` + cache invalidation for writes; see `api/fitness.ts`). Use the shared `api()` helper from `api/client.ts` — failed requests surface as toasts automatically.

## 4. Widget component

Create `frontend/src/widgets/<Name>Widget.tsx`. It renders **inside** `WidgetChrome` (the dashboard supplies the frame, title bar, and remove button), so the component only renders its content and should fill height (`h-full`) when it matters. See `FitnessCalendarWidget.tsx` for a full example with a dialog form and stats strip.

## 5. Registry entry

Register it in `frontend/src/widgets/widgetRegistry.ts`:

```ts
"fitness-calendar": {
  component: FitnessCalendarWidget,
  title: "Fitness Calendar",
  defaultSize: { w: 6, h: 5 },   // grid units (12 columns)
  icon: Dumbbell,                 // any lucide-react icon
},
```

The key is the `widget_key` persisted by the layout API — pick a stable kebab-case name. That's it: the widget now appears in the "Add widget" picker, and its position/size persist automatically. Adding it lands the widget on the **active pane**; panes are a dashboard-shell concern, so no widget code deals with them.

## 6. Tests

Add a controller slice test per module (`@WebMvcTest` + `@MockitoBean` service; see `WorkoutControllerTest`) covering the happy path, one validation failure, and the 404 mapping.
