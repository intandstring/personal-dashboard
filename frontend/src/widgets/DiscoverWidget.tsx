import { Check, Film, ImageOff, Loader2, Plus, Star, Tv } from "lucide-react";
import { ApiError } from "@/api/client";
import {
  useCreateWatchItem,
  useTrending,
  useWatchItems,
  useWatchStatuses,
} from "@/api/watching";
import type { MediaSearchResult, WatchItemRequest } from "@/api/types/watching";
import { MEDIA_TV } from "@/api/types/watching";
import { defaultCode } from "@/api/types/lookup";
import { tmdbPoster } from "@/lib/artwork";
import { Button } from "@/components/ui/button";

/** A stable key for "this title", matching the watch_item uniqueness rule. */
const identity = (mediaType: string, tmdbId: number) => `${mediaType}-${tmdbId}`;

/**
 * Trending films and series from TMDB, with one-click "add to watchlist". A
 * companion to the Watchlist widget: that one records what you've chosen, this
 * one helps you choose. Needs a TMDB key like search does — without one the
 * feed answers 503 and that message is shown inline.
 */
export function DiscoverWidget() {
  const { data: trending, isLoading, error } = useTrending();
  const { data: items } = useWatchItems();
  const { data: statuses } = useWatchStatuses();
  const createItem = useCreateWatchItem();

  // Added titles land in the default status (Watchlist) — the point of the widget.
  const defaultStatus = defaultCode(statuses);

  // Which trending titles are already tracked, so their button reads "On list".
  const onList = new Set(
    (items ?? [])
      .filter((i) => i.tmdbId != null)
      .map((i) => identity(i.mediaType, i.tmdbId as number)),
  );

  const add = (hit: MediaSearchResult) => {
    const request: WatchItemRequest = {
      title: hit.title,
      mediaType: hit.mediaType,
      status: defaultStatus,
      tmdbId: hit.tmdbId,
      posterPath: hit.posterPath ?? null,
      releaseYear: hit.releaseYear ?? null,
      overview: hit.overview ?? null,
      tmdbRating: hit.voteAverage ?? null,
    };
    createItem.mutate(request);
  };

  // A missing key is a 503 whose message names the setting to add; show it as-is.
  const message =
    error instanceof ApiError && error.status === 503
      ? error.message
      : error
        ? "Trending is unavailable right now."
        : null;

  return (
    <div className="@container flex h-full flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        <h3 className="text-sm font-medium">Trending this week</h3>
        {isLoading && <Loader2 className="size-4 animate-spin text-muted-foreground" />}
      </div>

      <div className="min-h-0 flex-1 overflow-auto">
        {message && <p className="py-4 text-sm text-muted-foreground">{message}</p>}

        {!message && !isLoading && (trending ?? []).length === 0 && (
          <p className="py-4 text-sm text-muted-foreground">Nothing trending right now.</p>
        )}

        {!message && (
          <ul className="grid grid-cols-2 gap-2 @sm:grid-cols-3 @lg:grid-cols-4">
            {(trending ?? []).map((hit) => {
              const poster = tmdbPoster(hit.posterPath, "w185");
              const added = onList.has(identity(hit.mediaType, hit.tmdbId));
              const MediaIcon = hit.mediaType === MEDIA_TV ? Tv : Film;
              return (
                <li key={identity(hit.mediaType, hit.tmdbId)} className="flex flex-col gap-1">
                  <div className="relative overflow-hidden rounded-md bg-muted">
                    {poster ? (
                      <img
                        src={poster}
                        alt=""
                        loading="lazy"
                        className="aspect-[2/3] w-full object-cover"
                      />
                    ) : (
                      <span className="flex aspect-[2/3] w-full items-center justify-center">
                        <ImageOff className="size-5 text-muted-foreground" />
                      </span>
                    )}
                    {hit.voteAverage != null && (
                      <span className="absolute left-1 top-1 inline-flex items-center gap-0.5 rounded bg-black/70 px-1 py-0.5 text-[10px] font-medium text-white">
                        <Star className="size-2.5 fill-amber-400 text-amber-400" aria-hidden />
                        {hit.voteAverage.toFixed(1)}
                      </span>
                    )}
                  </div>

                  <p className="truncate text-xs font-medium" title={hit.title}>
                    {hit.title}
                  </p>
                  <p className="flex items-center gap-1 text-[11px] text-muted-foreground">
                    <MediaIcon className="size-3 shrink-0" aria-hidden />
                    {hit.releaseYear ?? ""}
                  </p>

                  <Button
                    size="sm"
                    variant={added ? "outline" : "default"}
                    className="h-7 w-full text-xs"
                    disabled={added || createItem.isPending}
                    onClick={() => add(hit)}
                  >
                    {added ? (
                      <>
                        <Check className="size-3.5" />
                        On list
                      </>
                    ) : (
                      <>
                        <Plus className="size-3.5" />
                        Add
                      </>
                    )}
                  </Button>
                </li>
              );
            })}
          </ul>
        )}
      </div>

      <p className="text-[11px] text-muted-foreground">Data from TMDB</p>
    </div>
  );
}
