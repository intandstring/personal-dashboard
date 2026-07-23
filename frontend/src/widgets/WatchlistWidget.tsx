import { useState } from "react";
import { Film, ImageOff, Pencil, Plus, Tv } from "lucide-react";
import {
  useUpdateWatchItem,
  useWatchItems,
  useWatchStatuses,
  watchItemToRequest,
} from "@/api/watching";
import type { WatchItem } from "@/api/types/watching";
import { MEDIA_TV, STATUS_WATCHING } from "@/api/types/watching";
import { tmdbPoster } from "@/lib/artwork";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { WATCH_DIALOG_CLOSED, WatchItemDialog, type WatchDialogState } from "./WatchItemDialog";

type Filter = string | "ALL";

// Kept in code rather than the lookup table, for the same reason the game
// badges are: Tailwind only emits classes it can see in source, so class names
// stored in the database would be purged from the bundle.
const STATUS_BADGE: Record<string, string> = {
  WATCHING: "bg-green-500/15 text-green-700 dark:text-green-400",
  FINISHED: "bg-blue-500/15 text-blue-700 dark:text-blue-400",
  WATCHLIST: "bg-muted text-muted-foreground",
  DROPPED: "bg-red-500/15 text-red-700 dark:text-red-400",
};

const statusBadge = (code: string) => STATUS_BADGE[code] ?? "bg-muted text-muted-foreground";

/** Episodes in the given season, if TMDB gave us a count for it. */
function episodesIn(item: WatchItem, season: number | null): number | null {
  if (season === null || !item.seasonEpisodeCounts) return null;
  return item.seasonEpisodeCounts[season] ?? null;
}

/** "S2 · E5 of 10", falling back to "E5" when the season's length is unknown. */
function progressLabel(item: WatchItem): string | null {
  if (item.season === null && item.episode === null) return null;
  const parts: string[] = [];
  if (item.season !== null) parts.push(`S${item.season}`);
  if (item.episode !== null) {
    const total = episodesIn(item, item.season);
    parts.push(total ? `E${item.episode} of ${total}` : `E${item.episode}`);
  }
  return parts.join(" · ");
}

/**
 * At the last episode of the last known season there's nowhere for "+1" to go,
 * so the stepper is disabled. Unknown counts never block it — better to let the
 * user keep clicking than to guess a series has ended.
 */
function atFinalEpisode(item: WatchItem): boolean {
  if (item.season === null || item.episode === null || item.totalSeasons === null) return false;
  const inSeason = episodesIn(item, item.season);
  return inSeason !== null && item.season >= item.totalSeasons && item.episode >= inSeason;
}

export function WatchlistWidget() {
  const [filter, setFilter] = useState<Filter>("ALL");
  const [dialog, setDialog] = useState<WatchDialogState>(WATCH_DIALOG_CLOSED);

  const { data: statuses } = useWatchStatuses();
  const { data: items, isLoading } = useWatchItems(filter === "ALL" ? undefined : filter);
  const updateItem = useUpdateWatchItem();

  const statusLabel = (code: string) =>
    (statuses ?? []).find((s) => s.code === code)?.label ?? code;

  /**
   * One episode further. Rolls into the next season when TMDB's per-season
   * counts tell us this one has ended and another follows; without those counts
   * it just bumps the episode, since the app can't know where a season ends.
   */
  const nextEpisode = (item: WatchItem) => {
    const season = item.season ?? 1;
    const episode = item.episode ?? 0;
    const inSeason = episodesIn(item, season);
    const rollOver =
      inSeason !== null &&
      episode >= inSeason &&
      item.totalSeasons !== null &&
      season < item.totalSeasons;
    updateItem.mutate({
      id: item.id,
      request: {
        ...watchItemToRequest(item),
        season: rollOver ? season + 1 : season,
        episode: rollOver ? 1 : episode + 1,
      },
    });
  };

  return (
    <div className="@container flex h-full flex-col gap-2">
      <div className="flex items-center gap-2">
        <Tabs value={filter} onValueChange={(v) => setFilter(v as Filter)} className="min-w-0">
          <TabsList>
            <TabsTrigger value="ALL">All</TabsTrigger>
            {(statuses ?? []).map((s) => (
              <TabsTrigger key={s.code} value={s.code}>
                {s.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        <Button
          size="sm"
          className="ml-auto shrink-0"
          onClick={() => setDialog({ open: true, item: null })}
        >
          <Plus className="size-3.5" />
          Add
        </Button>
      </div>

      <div className="min-h-0 flex-1 divide-y overflow-auto">
        {isLoading && <p className="text-sm text-muted-foreground">Loading…</p>}

        {!isLoading && (items ?? []).length === 0 && (
          <p className="py-4 text-sm text-muted-foreground">
            {filter === "ALL"
              ? "Nothing here yet — add a film or series above."
              : `Nothing ${statusLabel(filter).toLowerCase()}.`}
          </p>
        )}

        {(items ?? []).map((item) => {
          const poster = tmdbPoster(item.posterPath, "w92");
          const progress = progressLabel(item);
          const showStepper = item.mediaType === MEDIA_TV && item.status === STATUS_WATCHING;
          const MediaIcon = item.mediaType === MEDIA_TV ? Tv : Film;

          return (
            <div key={item.id} className="group flex items-center gap-2 py-2">
              {poster ? (
                <img
                  src={poster}
                  alt=""
                  loading="lazy"
                  className="h-14 w-[38px] shrink-0 rounded-sm object-cover"
                />
              ) : (
                <span className="flex h-14 w-[38px] shrink-0 items-center justify-center rounded-sm bg-muted">
                  <ImageOff className="size-3.5 text-muted-foreground" />
                </span>
              )}

              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">{item.title}</p>
                <p className="flex items-center gap-1 text-xs text-muted-foreground">
                  <MediaIcon className="size-3.5 shrink-0" aria-hidden />
                  <span className="truncate">
                    {[
                      item.mediaType === MEDIA_TV ? "Series" : "Film",
                      item.releaseYear,
                      progress,
                      item.rating ? `${item.rating}/10` : null,
                      item.tmdbRating ? `★ ${item.tmdbRating.toFixed(1)}` : null,
                    ]
                      .filter(Boolean)
                      .join(" · ")}
                  </span>
                </p>
              </div>

              {/* The status is a colour *and* a word, so it never reads by
                  colour alone. Hidden on a narrow widget, where the row has to
                  choose between the badge and the controls. */}
              <Badge
                variant="secondary"
                className={`hidden shrink-0 @sm:inline-flex ${statusBadge(item.status)}`}
              >
                {statusLabel(item.status)}
              </Badge>

              {showStepper && (
                <Button
                  variant="outline"
                  size="sm"
                  className="shrink-0"
                  title={
                    atFinalEpisode(item)
                      ? "You're at the last episode"
                      : "Watched one more episode"
                  }
                  disabled={updateItem.isPending || atFinalEpisode(item)}
                  onClick={() => nextEpisode(item)}
                >
                  <Plus className="size-3.5" />1 ep
                </Button>
              )}

              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={`Edit ${item.title}`}
                className="shrink-0 opacity-0 transition-opacity group-hover:opacity-100 focus-visible:opacity-100"
                onClick={() => setDialog({ open: true, item })}
              >
                <Pencil className="size-3.5" />
              </Button>
            </div>
          );
        })}
      </div>

      <WatchItemDialog dialog={dialog} onClose={() => setDialog(WATCH_DIALOG_CLOSED)} />
    </div>
  );
}
