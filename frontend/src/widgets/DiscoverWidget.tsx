import { useState } from "react";
import { Check, Film, ImageOff, Loader2, Plus, Star, Tv } from "lucide-react";
import { ApiError } from "@/api/client";
import {
  useCreateWatchItem,
  useWatchDiscover,
  useWatchItems,
  useWatchStatuses,
} from "@/api/watching";
import type {
  MediaSearchResult,
  MediaType,
  WatchFeed,
  WatchItemRequest,
} from "@/api/types/watching";
import {
  FEED_TOP_RATED,
  FEED_TRENDING,
  MEDIA_MOVIE,
  MEDIA_TV,
} from "@/api/types/watching";
import { defaultCode } from "@/api/types/lookup";
import { tmdbPoster } from "@/lib/artwork";
import { Button } from "@/components/ui/button";
import { Pager } from "@/components/Pager";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

/** A stable key for "this title", matching the watch_item uniqueness rule. */
const identity = (mediaType: string, tmdbId: number) => `${mediaType}-${tmdbId}`;

const FEEDS: { code: WatchFeed; label: string }[] = [
  { code: FEED_TRENDING, label: "Trending" },
  { code: FEED_TOP_RATED, label: "Top rated" },
];

/**
 * Media type is single-select, so it reads as tabs rather than the multi-select
 * chips Playing Next uses for platforms. "All" is a real option for both feeds —
 * top rated has no combined endpoint upstream, so the backend merges the two.
 */
const MEDIA: { value: string; label: string; type: MediaType | null }[] = [
  { value: "ALL", label: "All", type: null },
  { value: MEDIA_MOVIE, label: "Films", type: MEDIA_MOVIE },
  { value: MEDIA_TV, label: "Series", type: MEDIA_TV },
];

/**
 * Trending and top-rated films and series from TMDB, with one-click "add to
 * watchlist". A companion to the Watchlist widget: that one records what you've
 * chosen, this one helps you choose. Needs a TMDB key like search does —
 * without one the feed answers 503 and that message is shown inline.
 */
export function DiscoverWidget() {
  const [feed, setFeed] = useState<WatchFeed>(FEED_TRENDING);
  const [media, setMedia] = useState("ALL");
  const [page, setPage] = useState(1);

  const mediaType = MEDIA.find((m) => m.value === media)?.type ?? null;
  const { data, isLoading, isFetching, error } = useWatchDiscover(feed, mediaType, page);
  const { data: items } = useWatchItems();
  const { data: statuses } = useWatchStatuses();
  const createItem = useCreateWatchItem();

  // Added titles land in the default status (Watchlist) — the point of the widget.
  const defaultStatus = defaultCode(statuses);

  // Which titles are already tracked, so their button reads "On list".
  const onList = new Set(
    (items ?? [])
      .filter((i) => i.tmdbId != null)
      .map((i) => identity(i.mediaType, i.tmdbId as number)),
  );

  // Changing what you're looking at restarts the pager: page 4 of trending
  // films has nothing to do with page 4 of top-rated series.
  const changeFeed = (next: WatchFeed) => {
    setFeed(next);
    setPage(1);
  };

  const changeMedia = (next: string) => {
    setMedia(next);
    setPage(1);
  };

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
        ? "Discovery is unavailable right now."
        : null;

  const results = data?.results ?? [];

  return (
    <div className="@container flex h-full flex-col gap-2">
      <div className="flex items-center gap-2">
        <Tabs value={feed} onValueChange={(v) => changeFeed(v as WatchFeed)} className="min-w-0">
          <TabsList>
            {FEEDS.map((f) => (
              <TabsTrigger key={f.code} value={f.code}>
                {f.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
        {isFetching && (
          <Loader2 className="size-4 shrink-0 animate-spin text-muted-foreground" />
        )}
      </div>

      <Tabs value={media} onValueChange={changeMedia} className="min-w-0">
        <TabsList>
          {MEDIA.map((m) => (
            <TabsTrigger key={m.value} value={m.value}>
              {m.label}
            </TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      <div className="min-h-0 flex-1 overflow-auto">
        {message && <p className="py-4 text-sm text-muted-foreground">{message}</p>}

        {!message && !isLoading && results.length === 0 && (
          <p className="py-4 text-sm text-muted-foreground">Nothing to show here.</p>
        )}

        {!message && (
          <ul className="grid grid-cols-2 gap-2 @sm:grid-cols-3 @lg:grid-cols-4">
            {results.map((hit) => {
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

      {!message && (
        <Pager
          page={data?.page ?? 1}
          totalPages={data?.totalPages ?? 1}
          onChange={setPage}
          disabled={isFetching}
        />
      )}

      <p className="text-[11px] text-muted-foreground">Data from TMDB</p>
    </div>
  );
}
