import { useEffect, useState } from "react";
import { Clock, Pencil, Plus, Star } from "lucide-react";
import {
  fetchTimeToBeat,
  useCreateGame,
  useDeleteGame,
  useGamePlatforms,
  useGameSearch,
  useGameStatuses,
  useGames,
  useUpdateGame,
} from "@/api/games";
import type {
  Game,
  GameRequest,
  GameSearchResult,
  GameStatus,
  GameStatusValue,
} from "@/api/types/games";
import { igdbCover } from "@/lib/artwork";
import { MediaSearchPicker } from "@/components/MediaSearchPicker";
import type { LookupValue } from "@/api/types/lookup";
import { defaultCode } from "@/api/types/lookup";
import { lookupIcon } from "./lookupIcons";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
} from "@/components/ui/select";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Textarea } from "@/components/ui/textarea";

type Filter = GameStatus | "ALL";

// Kept in code rather than the lookup table: Tailwind only emits classes it can
// see in source, so class names stored in the database would be purged.
const STATUS_BADGE: Record<string, string> = {
  PLAYING: "bg-green-500/15 text-green-700 dark:text-green-400",
  FINISHED: "bg-blue-500/15 text-blue-700 dark:text-blue-400",
  BACKLOG: "bg-muted text-muted-foreground",
  DROPPED: "bg-red-500/15 text-red-700 dark:text-red-400",
};

const statusBadge = (code: string) => STATUS_BADGE[code] ?? "bg-muted text-muted-foreground";

const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

/**
 * Formats an ISO date without going through Date: these are plain calendar
 * dates, and parsing them as UTC midnight shows the previous day west of GMT.
 * The year is dropped for the current year to keep the column narrow.
 */
function formatDate(iso: string) {
  const [year, month, day] = iso.split("-").map(Number);
  const thisYear = new Date().getFullYear();
  return `${day} ${MONTHS[month - 1]}${year === thisYear ? "" : ` ${year}`}`;
}

/**
 * Only the columns that appear in the wide layout are resizable. Title is
 * deliberately not: it absorbs whatever the others leave, which is both the
 * behaviour you want and the reason resizing never has to know which layout
 * is on screen — every handle lives in an `@xl`-only header and disappears
 * with it.
 *
 * Each divider sits on its column's *leading* edge, because that is the only
 * boundary that moves. Title flexes, so growing a column pushes its left edge
 * left while its right edge stays put — a trailing-edge handle sat frozen
 * under the cursor while the column slid the other way.
 */
const RESIZABLE = ["platform", "status", "date", "hours", "rating"] as const;
type ResizableColumn = (typeof RESIZABLE)[number];

const COLUMN_LABELS: Record<ResizableColumn, string> = {
  platform: "Platform",
  status: "Status",
  date: "Date",
  hours: "Hours",
  rating: "Rating",
};

/**
 * These sum to 388px, plus 36 for the edit button. The seven-column layout
 * therefore starts at `@xl` (576px) rather than `@md`: fixed columns no longer
 * compress to their content the way auto layout did, so switching any earlier
 * left Title with ~70px and truncating every game.
 */
const DEFAULT_WIDTHS: Record<ResizableColumn, number> = {
  platform: 88,
  status: 84,
  date: 104,
  hours: 56,
  rating: 56,
};

const MIN_WIDTH = 40;
/** The fixed actions column (`w-9`). */
const ACTIONS_WIDTH = 36;
/** Title never gives up its last readable sliver, whatever the drag says. */
const TITLE_MIN_WIDTH = 120;
const STORAGE_KEY = "game-library-column-widths";

type ColumnWidths = Record<ResizableColumn, number>;

function loadWidths(): ColumnWidths {
  try {
    const stored = localStorage.getItem(STORAGE_KEY);
    if (!stored) return DEFAULT_WIDTHS;
    const parsed = JSON.parse(stored) as Partial<Record<string, unknown>>;
    // Trust nothing from storage: a stale or hand-edited entry must not be
    // able to collapse a column to zero or bring the table down.
    const widths = { ...DEFAULT_WIDTHS };
    for (const key of RESIZABLE) {
      const value = parsed[key];
      if (typeof value === "number" && Number.isFinite(value)) {
        widths[key] = Math.max(MIN_WIDTH, value);
      }
    }
    return widths;
  } catch {
    return DEFAULT_WIDTHS;
  }
}

export function GameLibraryWidget() {
  const [widths, setWidths] = useState<ColumnWidths>(loadWidths);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(widths));
  }, [widths]);

  // The column whose divider is mid-drag; its grip stays lit while the
  // pointer wanders, since :hover cannot survive a captured drag.
  const [activeHandle, setActiveHandle] = useState<ResizableColumn | null>(null);

  /** The divider stops where Title would drop below its floor. */
  const maxWidthFor = (column: ResizableColumn, table: Element | null, w: ColumnWidths) => {
    if (!table) return Number.POSITIVE_INFINITY;
    const others = RESIZABLE.reduce((sum, c) => (c === column ? sum : sum + w[c]), 0);
    return Math.max(MIN_WIDTH, table.clientWidth - others - ACTIONS_WIDTH - TITLE_MIN_WIDTH);
  };

  const resize = (column: ResizableColumn) => (event: React.PointerEvent<HTMLElement>) => {
    event.preventDefault();
    const handle = event.currentTarget;
    const startX = event.clientX;
    const startWidth = widths[column];
    const maxWidth = maxWidthFor(column, handle.closest("table"), widths);

    // Capture keeps the drag alive past the window edge; the listeners live
    // on window regardless, so a refused capture changes nothing.
    try {
      handle.setPointerCapture(event.pointerId);
    } catch {
      // no live pointer to capture (e.g. synthetic events)
    }
    setActiveHandle(column);
    // Dragging over text would otherwise select it the whole way.
    document.body.style.userSelect = "none";

    // The divider rides the column's leading edge, so dragging left grows it —
    // and the divider tracks the cursor exactly.
    const onMove = (e: PointerEvent) =>
      setWidths((w) => ({
        ...w,
        [column]: Math.min(maxWidth, Math.max(MIN_WIDTH, startWidth - (e.clientX - startX))),
      }));
    const onUp = (e: PointerEvent) => {
      try {
        handle.releasePointerCapture(e.pointerId);
      } catch {
        // capture was never taken
      }
      window.removeEventListener("pointermove", onMove);
      window.removeEventListener("pointerup", onUp);
      window.removeEventListener("pointercancel", onUp);
      document.body.style.userSelect = "";
      setActiveHandle(null);
    };
    window.addEventListener("pointermove", onMove);
    window.addEventListener("pointerup", onUp);
    window.addEventListener("pointercancel", onUp);
  };

  const nudge = (column: ResizableColumn) => (event: React.KeyboardEvent) => {
    if (event.key !== "ArrowLeft" && event.key !== "ArrowRight") return;
    event.preventDefault();
    const table = event.currentTarget.closest("table");
    const step = event.shiftKey ? 16 : 4;
    // Arrows move the divider, matching the drag: left grows the column.
    const delta = event.key === "ArrowLeft" ? step : -step;
    setWidths((w) => ({
      ...w,
      [column]: Math.min(
        maxWidthFor(column, table, w),
        Math.max(MIN_WIDTH, w[column] + delta),
      ),
    }));
  };

  const resetColumn = (column: ResizableColumn) =>
    setWidths((w) => ({ ...w, [column]: DEFAULT_WIDTHS[column] }));

  const [filter, setFilter] = useState<Filter>("ALL");
  const [dialogGame, setDialogGame] = useState<Game | null | "new">(null);
  const { data: games } = useGames(filter === "ALL" ? undefined : filter);
  const { data: statuses } = useGameStatuses();
  const { data: platforms } = useGamePlatforms();
  const statusLabel = (code: string) =>
    (statuses ?? []).find((s) => s.code === code)?.label ?? code;

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        <Tabs value={filter} onValueChange={(v) => setFilter(v as Filter)}>
          <TabsList>
            <TabsTrigger value="ALL">All</TabsTrigger>
            {(statuses ?? []).map((s) => (
              <TabsTrigger key={s.code} value={s.code}>
                {s.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        <Button size="sm" onClick={() => setDialogGame("new")}>
          <Plus className="size-4" />
          Add
        </Button>
      </div>
      {/* Container (not viewport) queries: the widget is resizable, so the
          breakpoint that matters is this box's width, not the screen's. */}
      <div className="@container min-h-0 flex-1 overflow-auto">
        {/* Fixed layout only in the wide view: it is what lets a column be
            dragged narrower than its content. The compact view keeps auto
            layout, where the folded line needs to size itself. */}
        <table className="w-full text-sm @xl:table-fixed">
          <thead className="sticky top-0 bg-card text-left text-xs text-muted-foreground">
            <tr>
              <th className="py-1.5 pr-2 font-medium">Title</th>
              {RESIZABLE.map((column) => (
                <ResizableHeader
                  key={column}
                  label={COLUMN_LABELS[column]}
                  width={widths[column]}
                  // Status survives into the compact view, so it keeps its
                  // width there too — the grip is what hides, not the column.
                  className={column === "status" ? "" : "hidden @xl:table-cell"}
                  active={activeHandle === column}
                  onResize={resize(column)}
                  onKeyDown={nudge(column)}
                  onReset={() => resetColumn(column)}
                />
              ))}
              <th className="w-9 py-1.5 font-medium" aria-label="Actions"></th>
            </tr>
          </thead>
          <tbody>
            {(games ?? []).map((game) => (
              <tr key={game.id} className="border-t">
                {/* max-w-0 + w-full makes this cell absorb the leftover width,
                    which is what gives truncate something definite to work with. */}
                <td className="w-full max-w-0 py-1.5 pr-2">
                  <div className="flex items-center gap-2">
                    {/* Only games added from IGDB have a cover; hand-typed rows
                        show no placeholder, so the column doesn't grow for them. */}
                    {igdbCover(game.igdbCoverId, "t_cover_small") && (
                      <img
                        src={igdbCover(game.igdbCoverId, "t_cover_small")!}
                        alt=""
                        loading="lazy"
                        className="h-8 w-6 shrink-0 rounded-sm object-cover"
                      />
                    )}
                    <div className="min-w-0">
                      <div className="truncate font-medium">{game.title}</div>
                      {/* Developer sits under the title in the wide view, where
                          there's no column for it; the compact view folds it in
                          with everything else below. */}
                      {game.developer && (
                        <div className="hidden truncate text-xs text-muted-foreground @xl:block">
                          {game.developer}
                        </div>
                      )}
                      <div className="truncate text-xs text-muted-foreground @xl:hidden">
                        <CompactMeta game={game} platforms={platforms} statuses={statuses} />
                      </div>
                    </div>
                  </div>
                </td>
                {/* Cells clip rather than push back, so a column narrowed by
                    the handle actually stays narrow. pl-2 mirrors the header,
                    keeping content aligned and clear of the divider. */}
                <td className="hidden truncate py-1.5 pr-2 pl-2 text-muted-foreground @xl:table-cell">
                  {game.platform ? (
                    <PlatformLabel
                      platform={(platforms ?? []).find((p) => p.code === game.platform)}
                      code={game.platform}
                    />
                  ) : (
                    "—"
                  )}
                </td>
                <td className="truncate py-1.5 pr-2 pl-2">
                  <Badge className={statusBadge(game.status)}>{statusLabel(game.status)}</Badge>
                </td>
                <td className="hidden truncate py-1.5 pr-2 pl-2 whitespace-nowrap text-muted-foreground @xl:table-cell">
                  <GameDate game={game} statuses={statuses} />
                </td>
                <td className="hidden truncate py-1.5 pr-2 pl-2 @xl:table-cell">{game.hoursPlayed}</td>
                <td className="hidden truncate py-1.5 pr-2 pl-2 @xl:table-cell">{game.rating ?? "—"}</td>
                <td className="py-1.5 text-right">
                  <Button
                    variant="ghost"
                    size="icon-sm"
                    aria-label={`Edit ${game.title}`}
                    onClick={() => setDialogGame(game)}
                  >
                    <Pencil className="size-3.5" />
                  </Button>
                </td>
              </tr>
            ))}
            {(games ?? []).length === 0 && (
              <tr>
                <td colSpan={7} className="py-4 text-center text-muted-foreground">
                  No games here yet.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
      <GameDialog game={dialogGame} onClose={() => setDialogGame(null)} />
    </div>
  );
}

interface ResizableHeaderProps {
  label: string;
  width: number;
  className?: string;
  /** True while this column's divider is mid-drag; keeps the grip lit. */
  active: boolean;
  onResize: (event: React.PointerEvent<HTMLElement>) => void;
  onKeyDown: (event: React.KeyboardEvent) => void;
  onReset: () => void;
}

/**
 * A header cell whose leading edge is a draggable divider, marked by an
 * always-visible grip pill — it brightens on hover or focus and stretches to
 * full height while dragging. The divider is a focusable separator, so arrow
 * keys move it too (shift for bigger steps) and double-click resets the
 * column.
 *
 * The label truncates in an inner span: `truncate` on the th itself would
 * clip an absolutely-positioned child hanging past the edge — which is
 * exactly where the grip lives.
 */
function ResizableHeader({
  label,
  width,
  className = "",
  active,
  onResize,
  onKeyDown,
  onReset,
}: ResizableHeaderProps) {
  return (
    // pl-2 keeps the label clear of the grip pill straddling the leading edge.
    <th style={{ width }} className={`relative py-1.5 pr-2 pl-2 font-medium ${className}`}>
      <span className="block truncate">{label}</span>
      <span
        role="separator"
        aria-orientation="vertical"
        aria-label={`Resize ${label} column`}
        tabIndex={0}
        onPointerDown={onResize}
        onKeyDown={onKeyDown}
        onDoubleClick={onReset}
        title="Drag to resize · double-click to reset"
        // Straddles the boundary: a 12px hit area centred on the cell edge.
        className="group/grip absolute inset-y-0 -left-1.5 hidden w-3 cursor-col-resize touch-none select-none items-center justify-center focus-visible:outline-none @xl:flex"
      >
        <span
          className={`w-[3px] rounded-full transition-all duration-150 ${
            active
              ? "h-full bg-primary"
              : "h-3.5 bg-muted-foreground/40 group-hover/grip:h-5 group-hover/grip:bg-primary group-focus-visible/grip:h-5 group-focus-visible/grip:bg-primary"
          }`}
        />
      </span>
    </th>
  );
}

/**
 * The most recent milestone: how the game ended if it has, otherwise when it
 * started. The end date is labelled by its status ("Finished 19 Jul 2026",
 * "Dropped 1 Jul 2026") since the same field means different things per row.
 */
function gameDate(game: Game, statuses?: GameStatusValue[]) {
  const endDateLabel = (statuses ?? []).find((s) => s.code === game.status)?.endDateLabel;
  if (game.endedAt && endDateLabel) {
    return { text: `${endDateLabel} ${formatDate(game.endedAt)}`, isEnd: true };
  }
  if (game.startedAt) {
    return { text: `Started ${formatDate(game.startedAt)}`, isEnd: false };
  }
  return null;
}

function GameDate({ game, statuses }: { game: Game; statuses?: GameStatusValue[] }) {
  const date = gameDate(game, statuses);
  // No date is left blank, not dashed — a backlog game simply has no date yet.
  if (!date) return null;
  return <span className={date.isEnd ? "text-foreground" : undefined}>{date.text}</span>;
}

/**
 * Everything the narrow layout drops from its own columns, folded into one
 * line under the title — so shrinking the widget costs space, not information.
 */
function CompactMeta({
  game,
  platforms,
  statuses,
}: {
  game: Game;
  platforms?: LookupValue[];
  statuses?: GameStatusValue[];
}) {
  const parts: string[] = [];
  if (game.developer) parts.push(game.developer);
  if (game.platform) {
    parts.push((platforms ?? []).find((p) => p.code === game.platform)?.label ?? game.platform);
  }
  const date = gameDate(game, statuses);
  if (date) parts.push(date.text);
  if (game.hoursPlayed) parts.push(`${game.hoursPlayed}h`);
  if (game.rating != null) parts.push(`★ ${game.rating}`);
  return <>{parts.join(" · ") || "—"}</>;
}

function PlatformLabel({ platform, code }: { platform?: LookupValue; code: string }) {
  const Icon = lookupIcon(platform?.icon);
  return (
    <span className="inline-flex items-center gap-1.5 whitespace-nowrap">
      <Icon className="size-4 shrink-0" />
      {platform?.label ?? code}
    </span>
  );
}

const selectClass =
  "h-8 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50";

function GameDialog({ game, onClose }: { game: Game | null | "new"; onClose: () => void }) {
  const createGame = useCreateGame();
  const updateGame = useUpdateGame();
  const deleteGame = useDeleteGame();

  const { data: platforms } = useGamePlatforms();
  const { data: statuses } = useGameStatuses();
  const defaultStatus = defaultCode(statuses);

  const editing = game !== null && game !== "new" ? game : null;
  const open = game !== null;

  const [title, setTitle] = useState("");
  const [platform, setPlatform] = useState("");
  const [status, setStatus] = useState<GameStatus>("");
  const [rating, setRating] = useState("");
  const [hours, setHours] = useState("0");
  const [startedAt, setStartedAt] = useState("");
  const [endedAt, setEndedAt] = useState("");
  const [notes, setNotes] = useState("");
  const [lastKey, setLastKey] = useState("");
  // Metadata from IGDB; carried through a save but never typed by hand.
  const [igdbId, setIgdbId] = useState<number | null>(null);
  const [igdbCoverId, setIgdbCoverId] = useState<string | null>(null);
  const [releasedAt, setReleasedAt] = useState<string | null>(null);
  const [igdbRating, setIgdbRating] = useState<number | null>(null);
  const [developer, setDeveloper] = useState<string | null>(null);
  const [hoursToBeat, setHoursToBeat] = useState<number | null>(null);

  const [query, setQuery] = useState("");
  const { data: searchResults, isFetching: searching, error: searchError } = useGameSearch(query);

  // The selected status decides whether this game has an end date (and what
  // it's called) and whether it has a start date at all — a backlog game
  // hasn't been started, so it shows no "Started" field.
  const selectedStatus = (statuses ?? []).find((s) => s.code === status);
  const endDateLabel = selectedStatus?.endDateLabel;
  const tracksStarted = selectedStatus?.tracksStarted ?? true;

  // Status list arrives asynchronously, so key on it too.
  // Closing clears the seed key, so reopening — even to add another game —
  // always re-seeds instead of keeping the last one's typed-in values.
  if (!open && lastKey !== "") setLastKey("");
  const key = `${open}-${editing?.id ?? "new"}-${defaultStatus}`;
  if (open && key !== lastKey) {
    setLastKey(key);
    setTitle(editing?.title ?? "");
    setPlatform(editing?.platform ?? "");
    setStatus(editing?.status ?? defaultStatus);
    setRating(editing?.rating != null ? String(editing.rating) : "");
    setHours(String(editing?.hoursPlayed ?? 0));
    setStartedAt(editing?.startedAt ?? "");
    setEndedAt(editing?.endedAt ?? "");
    setNotes(editing?.notes ?? "");
    setIgdbId(editing?.igdbId ?? null);
    setIgdbCoverId(editing?.igdbCoverId ?? null);
    setReleasedAt(editing?.releasedAt ?? null);
    setIgdbRating(editing?.igdbRating ?? null);
    setDeveloper(editing?.developer ?? null);
    setHoursToBeat(editing?.hoursToBeat ?? null);
    setQuery("");
  }

  /**
   * Picking a search result fills the form and leaves it all editable — IGDB's
   * platform guess in particular is only ever a guess, and a game you own on
   * two systems needs correcting.
   */
  const pick = (hit: GameSearchResult) => {
    setTitle(hit.name);
    setIgdbId(hit.igdbId);
    setIgdbCoverId(hit.coverImageId ?? null);
    setReleasedAt(hit.releasedAt ?? null);
    setIgdbRating(hit.igdbRating ?? null);
    setDeveloper(hit.developer ?? null);
    if (hit.platformCode) setPlatform(hit.platformCode);
    // Time-to-beat is a second IGDB call, made only for the picked game; it
    // lands slightly later and is best-effort, so a miss just leaves it blank.
    setHoursToBeat(null);
    fetchTimeToBeat(hit.igdbId).then(setHoursToBeat);
  };

  const save = () => {
    const request: GameRequest = {
      title: title.trim(),
      platform: platform || null,
      status,
      rating: rating === "" ? null : Number(rating),
      hoursPlayed: Number(hours) || 0,
      // A status that doesn't track a start never sends one, whatever's in state.
      startedAt: tracksStarted ? startedAt || null : null,
      // Statuses without an end date never send one, whatever was typed before.
      endedAt: endDateLabel ? endedAt || null : null,
      notes: notes || null,
      igdbId,
      igdbCoverId,
      releasedAt,
      igdbRating,
      developer,
      hoursToBeat,
    };
    const action = editing
      ? updateGame.mutateAsync({ id: editing.id, request })
      : createGame.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing) deleteGame.mutateAsync(editing.id).then(onClose);
  };

  return (
    <Dialog open={open} onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit game" : "Add game"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          {/* Search only helps when adding: an existing row already has its
              IGDB identity, and re-pointing it would break the uniqueness rule. */}
          {!editing && (
            <div className="grid gap-2">
              <Label>Search</Label>
              <MediaSearchPicker
                placeholder="Search games…"
                attribution="Data from IGDB"
                results={(searchResults ?? []).map((r) => ({
                  key: String(r.igdbId),
                  title: r.name,
                  subtitle: r.releasedAt?.slice(0, 4),
                  imageUrl: igdbCover(r.coverImageId, "t_cover_small"),
                }))}
                isFetching={searching}
                error={searchError}
                onSearch={setQuery}
                onPick={(k) => {
                  const hit = (searchResults ?? []).find((r) => String(r.igdbId) === k);
                  if (hit) pick(hit);
                }}
              />
              <p className="text-xs text-muted-foreground">…or just fill it in below.</p>
            </div>
          )}
          <div className="flex gap-3">
            {igdbCover(igdbCoverId, "t_cover_big") && (
              <img
                src={igdbCover(igdbCoverId, "t_cover_big")!}
                alt=""
                className="h-28 w-[74px] shrink-0 rounded-md object-cover"
              />
            )}
            <div className="grid min-w-0 flex-1 gap-2">
              <Label htmlFor="game-title">Title</Label>
              <Input id="game-title" value={title} onChange={(e) => setTitle(e.target.value)} />
              {/* Read-only IGDB metadata, shown only when the pick supplied it. */}
              {(developer || igdbRating != null || hoursToBeat != null) && (
                <p className="flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-muted-foreground">
                  {developer && <span className="truncate">{developer}</span>}
                  {igdbRating != null && (
                    <span className="inline-flex items-center gap-0.5">
                      <Star className="size-3 fill-amber-400 text-amber-400" aria-hidden />
                      {Math.round(igdbRating)}/100
                    </span>
                  )}
                  {hoursToBeat != null && (
                    <span className="inline-flex items-center gap-0.5">
                      <Clock className="size-3" aria-hidden />~{hoursToBeat}h to beat
                    </span>
                  )}
                </p>
              )}
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="game-platform">Platform</Label>
              <Select
                value={platform}
                onValueChange={(value) => setPlatform(value ?? "")}
              >
                <SelectTrigger id="game-platform" className="w-full">
                  {platform ? (
                    <PlatformLabel
                      platform={(platforms ?? []).find((p) => p.code === platform)}
                      code={platform}
                    />
                  ) : (
                    <span className="text-muted-foreground">None</span>
                  )}
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="">None</SelectItem>
                  {(platforms ?? []).map((p) => (
                    <SelectItem key={p.code} value={p.code}>
                      <PlatformLabel platform={p} code={p.code} />
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="grid gap-2">
              <Label htmlFor="game-status">Status</Label>
              <select
                id="game-status"
                className={selectClass}
                value={status}
                onChange={(e) => setStatus(e.target.value as GameStatus)}
              >
                {(statuses ?? []).map((s) => (
                  <option key={s.code} value={s.code}>
                    {s.label}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="game-hours">Hours played</Label>
              <Input
                id="game-hours"
                type="number"
                min={0}
                step={0.5}
                value={hours}
                onChange={(e) => setHours(e.target.value)}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="game-rating">Rating (1–10)</Label>
              <Input
                id="game-rating"
                type="number"
                min={1}
                max={10}
                value={rating}
                onChange={(e) => setRating(e.target.value)}
                placeholder="—"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            {/* Only statuses that track a start offer the field (game_status.tracks_started). */}
            {tracksStarted && (
              <div className="grid gap-2">
                <Label htmlFor="game-started">Started</Label>
                <Input
                  id="game-started"
                  type="date"
                  value={startedAt}
                  onChange={(e) => setStartedAt(e.target.value)}
                />
              </div>
            )}
            {/* Only statuses that name an end date offer one (game_status.end_date_label). */}
            {endDateLabel && (
              <div className="grid gap-2">
                <Label htmlFor="game-ended">{endDateLabel}</Label>
                <Input
                  id="game-ended"
                  type="date"
                  value={endedAt}
                  onChange={(e) => setEndedAt(e.target.value)}
                />
              </div>
            )}
          </div>
          <div className="grid gap-2">
            <Label htmlFor="game-notes">Notes</Label>
            <Textarea
              id="game-notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Optional"
            />
          </div>
        </div>
        <DialogFooter>
          {editing && (
            <Button variant="destructive" onClick={remove}>
              Delete
            </Button>
          )}
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={save} disabled={!title.trim()}>
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
