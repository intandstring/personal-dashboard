import { useEffect, useState } from "react";
import { Pencil, Plus } from "lucide-react";
import {
  useCreateGame,
  useDeleteGame,
  useGamePlatforms,
  useGameStatuses,
  useGames,
  useUpdateGame,
} from "@/api/games";
import type { Game, GameRequest, GameStatus, GameStatusValue } from "@/api/types/games";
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
 */
const RESIZABLE = ["platform", "status", "date", "hours", "rating"] as const;
type ResizableColumn = (typeof RESIZABLE)[number];

/**
 * These sum to 348px, plus 36 for the edit button. The seven-column layout
 * therefore starts at `@xl` (576px) rather than `@md`: fixed columns no longer
 * compress to their content the way auto layout did, so switching any earlier
 * left Title with ~70px and truncating every game.
 */
const DEFAULT_WIDTHS: Record<ResizableColumn, number> = {
  platform: 80,
  status: 76,
  date: 96,
  hours: 48,
  rating: 48,
};

const MIN_WIDTH = 40;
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

  const resize = (column: ResizableColumn) => (event: React.PointerEvent) => {
    event.preventDefault();
    const startX = event.clientX;
    const startWidth = widths[column];

    const onMove = (e: PointerEvent) =>
      setWidths((w) => ({
        ...w,
        [column]: Math.max(MIN_WIDTH, startWidth + e.clientX - startX),
      }));
    const onUp = () => {
      window.removeEventListener("pointermove", onMove);
      window.removeEventListener("pointerup", onUp);
      document.body.style.userSelect = "";
    };

    // Dragging over text would otherwise select it the whole way.
    document.body.style.userSelect = "none";
    window.addEventListener("pointermove", onMove);
    window.addEventListener("pointerup", onUp);
  };

  const nudge = (column: ResizableColumn) => (event: React.KeyboardEvent) => {
    const step = event.shiftKey ? 16 : 4;
    if (event.key === "ArrowLeft" || event.key === "ArrowRight") {
      event.preventDefault();
      const delta = event.key === "ArrowLeft" ? -step : step;
      setWidths((w) => ({ ...w, [column]: Math.max(MIN_WIDTH, w[column] + delta) }));
    }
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
              <ResizableHeader
                label="Platform"
                width={widths.platform}
                className="hidden @xl:table-cell"
                onResize={resize("platform")}
                onKeyDown={nudge("platform")}
                onReset={() => resetColumn("platform")}
              />
              {/* Status survives into the compact view, so it keeps its width
                  there too — the handle is what hides, not the column. */}
              <ResizableHeader
                label="Status"
                width={widths.status}
                onResize={resize("status")}
                onKeyDown={nudge("status")}
                onReset={() => resetColumn("status")}
              />
              <ResizableHeader
                label="Date"
                width={widths.date}
                className="hidden @xl:table-cell"
                onResize={resize("date")}
                onKeyDown={nudge("date")}
                onReset={() => resetColumn("date")}
              />
              <ResizableHeader
                label="Hours"
                width={widths.hours}
                className="hidden @xl:table-cell"
                onResize={resize("hours")}
                onKeyDown={nudge("hours")}
                onReset={() => resetColumn("hours")}
              />
              <ResizableHeader
                label="Rating"
                width={widths.rating}
                className="hidden @xl:table-cell"
                onResize={resize("rating")}
                onKeyDown={nudge("rating")}
                onReset={() => resetColumn("rating")}
              />
              <th className="w-9 py-1.5 font-medium" aria-label="Actions"></th>
            </tr>
          </thead>
          <tbody>
            {(games ?? []).map((game) => (
              <tr key={game.id} className="border-t">
                {/* max-w-0 + w-full makes this cell absorb the leftover width,
                    which is what gives truncate something definite to work with. */}
                <td className="w-full max-w-0 py-1.5 pr-2">
                  <div className="truncate font-medium">{game.title}</div>
                  <div className="truncate text-xs text-muted-foreground @xl:hidden">
                    <CompactMeta game={game} platforms={platforms} statuses={statuses} />
                  </div>
                </td>
                {/* Cells clip rather than push back, so a column narrowed by
                    the handle actually stays narrow. */}
                <td className="hidden truncate py-1.5 pr-2 text-muted-foreground @xl:table-cell">
                  {game.platform ? (
                    <PlatformLabel
                      platform={(platforms ?? []).find((p) => p.code === game.platform)}
                      code={game.platform}
                    />
                  ) : (
                    "—"
                  )}
                </td>
                <td className="truncate py-1.5 pr-2">
                  <Badge className={statusBadge(game.status)}>{statusLabel(game.status)}</Badge>
                </td>
                <td className="hidden truncate py-1.5 pr-2 whitespace-nowrap text-muted-foreground @xl:table-cell">
                  <GameDate game={game} statuses={statuses} />
                </td>
                <td className="hidden truncate py-1.5 pr-2 @xl:table-cell">{game.hoursPlayed}</td>
                <td className="hidden truncate py-1.5 pr-2 @xl:table-cell">{game.rating ?? "—"}</td>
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
  onResize: (event: React.PointerEvent) => void;
  onKeyDown: (event: React.KeyboardEvent) => void;
  onReset: () => void;
}

/**
 * A header cell with a drag handle on its trailing edge. The handle is a
 * focusable separator, so the column can also be sized with the arrow keys
 * (shift for bigger steps) and reset with a double-click.
 */
function ResizableHeader({
  label,
  width,
  className = "",
  onResize,
  onKeyDown,
  onReset,
}: ResizableHeaderProps) {
  return (
    <th
      style={{ width }}
      className={`relative truncate py-1.5 pr-2 font-medium ${className}`}
    >
      {label}
      <span
        role="separator"
        aria-orientation="vertical"
        aria-label={`Resize ${label} column`}
        tabIndex={0}
        onPointerDown={onResize}
        onKeyDown={onKeyDown}
        onDoubleClick={onReset}
        title={`Drag to resize · double-click to reset`}
        // Sits half over the gap so it is grabbable without stealing clicks
        // from the header text.
        className="absolute top-0 -right-0.5 hidden h-full w-1.5 cursor-col-resize rounded-full hover:bg-border focus-visible:bg-ring focus-visible:outline-none @xl:block"
      />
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
  if (!date) return <>—</>;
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

  // "Finished"/"Dropped"/undefined — the selected status decides whether this
  // game has an end date at all, and what the field is called.
  const endDateLabel = (statuses ?? []).find((s) => s.code === status)?.endDateLabel;

  // Status list arrives asynchronously, so key on it too.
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
  }

  const save = () => {
    const request: GameRequest = {
      title: title.trim(),
      platform: platform || null,
      status,
      rating: rating === "" ? null : Number(rating),
      hoursPlayed: Number(hours) || 0,
      startedAt: startedAt || null,
      // Statuses without an end date never send one, whatever was typed before.
      endedAt: endDateLabel ? endedAt || null : null,
      notes: notes || null,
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
          <div className="grid gap-2">
            <Label htmlFor="game-title">Title</Label>
            <Input id="game-title" value={title} onChange={(e) => setTitle(e.target.value)} />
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
            <div className="grid gap-2">
              <Label htmlFor="game-started">Started</Label>
              <Input
                id="game-started"
                type="date"
                value={startedAt}
                onChange={(e) => setStartedAt(e.target.value)}
              />
            </div>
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
