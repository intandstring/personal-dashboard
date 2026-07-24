import { Film, ImageOff, Plus, Tv } from "lucide-react";
import { useUpdateWatchItem, useWatchItems } from "@/api/watching";
import type { WatchItem } from "@/api/types/watching";
import { MEDIA_TV, STATUS_WATCHING } from "@/api/types/watching";
import { tmdbPoster } from "@/lib/artwork";
import { atFinalEpisode, nextEpisodeRequest, progressLabel } from "@/lib/watchProgress";
import { Button } from "@/components/ui/button";

/**
 * What you're part-way through, mirroring Now Playing for games: a read-only
 * view of everything already on the watchlist with status Watching, plus the
 * one control that matters day to day — "+1 ep".
 *
 * Deliberately has no Add button. Things arrive here by being marked Watching
 * in the Watchlist or Discover widgets, so this stays a glanceable "where was
 * I" panel rather than a second place to manage the list.
 */
export function NowWatchingWidget() {
  const { data: items, isLoading } = useWatchItems(STATUS_WATCHING);
  const updateItem = useUpdateWatchItem();

  if (isLoading) {
    return <p className="text-sm text-muted-foreground">Loading…</p>;
  }

  if (!items || items.length === 0) {
    return (
      <p className="text-sm text-muted-foreground">
        Nothing in progress — mark a film or series as “Watching” in your watchlist.
      </p>
    );
  }

  const nextEpisode = (item: WatchItem) => {
    updateItem.mutate({ id: item.id, request: nextEpisodeRequest(item) });
  };

  return (
    <ul className="@container flex flex-col gap-2">
      {items.map((item) => {
        const poster = tmdbPoster(item.posterPath, "w92");
        const progress = progressLabel(item);
        const isSeries = item.mediaType === MEDIA_TV;
        const MediaIcon = isSeries ? Tv : Film;
        const done = atFinalEpisode(item);

        return (
          <li
            key={item.id}
            className="flex items-center justify-between gap-2 rounded-lg border px-2 py-2"
          >
            {poster ? (
              <img
                src={poster}
                alt=""
                loading="lazy"
                className="h-12 w-8 shrink-0 rounded-sm object-cover"
              />
            ) : (
              <span className="flex h-12 w-8 shrink-0 items-center justify-center rounded-sm bg-muted">
                <ImageOff className="size-3.5 text-muted-foreground" />
              </span>
            )}

            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium">{item.title}</p>
              <p className="flex items-center gap-1 text-xs text-muted-foreground">
                <MediaIcon className="size-3.5 shrink-0" aria-hidden />
                <span className="truncate">
                  {[progress ?? (isSeries ? "Not started" : null), item.releaseYear]
                    .filter(Boolean)
                    .join(" · ")}
                </span>
              </p>
            </div>

            {/* Only a series has episodes to step through; a film in progress
                is just a film you haven't finished. */}
            {isSeries && (
              <Button
                variant="outline"
                size="sm"
                className="shrink-0"
                title={done ? "You're at the last episode" : "Watched one more episode"}
                disabled={updateItem.isPending || done}
                onClick={() => nextEpisode(item)}
              >
                <Plus className="size-3.5" />1 ep
              </Button>
            )}
          </li>
        );
      })}
    </ul>
  );
}
