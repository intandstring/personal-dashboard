import { useState } from "react";
import { CalendarDays, Check, ImageOff, Loader2, Plus, Star } from "lucide-react";
import { ApiError } from "@/api/client";
import {
  useCreateGame,
  useGameDiscover,
  useGamePlatforms,
  useGames,
  useGameStatuses,
} from "@/api/games";
import type { GameFeed, GameRequest, GameSearchResult } from "@/api/types/games";
import { FEED_POPULAR, FEED_TOP_RATED, FEED_UPCOMING } from "@/api/types/games";
import { defaultCode } from "@/api/types/lookup";
import { igdbCover } from "@/lib/artwork";
import { Button } from "@/components/ui/button";
import { Pager } from "@/components/Pager";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

const STORAGE_KEY = "playing-next-platforms";

/**
 * The platform filter is a per-browser preference, like the weather widget's
 * city: it says what *you* can play on, which isn't dashboard data worth a
 * table. Unknown codes are dropped on load, so removing a platform from the
 * lookup can't leave a filter pinned to something that no longer exists.
 */
function loadPlatforms(): string[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as unknown;
    return Array.isArray(parsed) ? parsed.filter((c): c is string => typeof c === "string") : [];
  } catch {
    return [];
  }
}

/**
 * The three feeds, in tab order. Kept here rather than in the lookup tables for
 * the same reason the backend keeps them as constants: each is a different IGDB
 * query, so a database row could not supply the behaviour behind it.
 */
const FEEDS: { code: GameFeed; label: string; empty: string }[] = [
  { code: FEED_UPCOMING, label: "Upcoming", empty: "Nothing announced right now." },
  { code: FEED_TOP_RATED, label: "Top rated", empty: "No recent highly-rated games." },
  { code: FEED_POPULAR, label: "Popular", empty: "Nothing trending right now." },
];

/** "Mar 2027" — a release date is about the month, not the day. */
function releaseLabel(iso: string | undefined): string | null {
  if (!iso) return null;
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return null;
  return date.toLocaleDateString(undefined, { month: "short", year: "numeric" });
}

/**
 * IGDB discovery for the game library: what's coming, what reviewed well, and
 * what people are playing — each a tab, each one click from your backlog. The
 * games counterpart to the Discover widget, kept separate so a dashboard can
 * carry one without the other.
 *
 * Needs IGDB credentials like game search does; without them the feed answers
 * 503 and that message is shown inline rather than as a broken widget.
 */
export function PlayingNextWidget() {
  const [feed, setFeed] = useState<GameFeed>(FEED_UPCOMING);
  const [platforms, setPlatforms] = useState<string[]>(loadPlatforms);
  const [page, setPage] = useState(1);

  const { data, isLoading, isFetching, error } = useGameDiscover(feed, platforms, page);
  const results = data?.results;
  const { data: library } = useGames();
  const { data: statuses } = useGameStatuses();
  const { data: allPlatforms } = useGamePlatforms();
  const createGame = useCreateGame();

  // Changing the feed or the filter restarts the pager: page 4 of upcoming
  // Switch games has nothing to do with page 4 of popular PC ones.
  const changeFeed = (next: GameFeed) => {
    setFeed(next);
    setPage(1);
  };

  const togglePlatform = (code: string) => {
    setPage(1);
    setPlatforms((current) => {
      const next = current.includes(code)
        ? current.filter((c) => c !== code)
        : [...current, code];
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      return next;
    });
  };

  // Added games land in the default status (Backlog) — the point of the widget.
  const defaultStatus = defaultCode(statuses);

  // Which of these are already owned, so their button reads "In library".
  const owned = new Set(
    (library ?? []).filter((g) => g.igdbId != null).map((g) => g.igdbId as number),
  );

  const add = (hit: GameSearchResult) => {
    const request: GameRequest = {
      title: hit.name,
      platform: hit.platformCode ?? null,
      status: defaultStatus,
      hoursPlayed: 0,
      igdbId: hit.igdbId,
      igdbCoverId: hit.coverImageId ?? null,
      releasedAt: hit.releasedAt ?? null,
      igdbRating: hit.igdbRating ?? null,
      developer: hit.developer ?? null,
    };
    createGame.mutate(request);
  };

  // A missing credential is a 503 whose message names the setting to add.
  const message =
    error instanceof ApiError && error.status === 503
      ? error.message
      : error
        ? "Game discovery is unavailable right now."
        : null;

  const active = FEEDS.find((f) => f.code === feed) ?? FEEDS[0];

  return (
    <div className="@container flex h-full flex-col gap-2">
      <div className="flex items-center gap-2">
        <Tabs value={feed} onValueChange={(v) => changeFeed(v as GameFeed)} className="min-w-0">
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

      {/* Platform filter. Nothing selected means no filter — an empty grid is a
          worse answer to "show me everything" than the whole list. Selecting
          only consoles is also what drops mobile-only games, since they match
          none of them. */}
      <div className="flex flex-wrap items-center gap-1">
        {(allPlatforms ?? []).map((p) => {
          const on = platforms.includes(p.code);
          return (
            <Button
              key={p.code}
              type="button"
              size="sm"
              variant={on ? "default" : "outline"}
              aria-pressed={on}
              className="h-6 px-2 text-[11px]"
              onClick={() => togglePlatform(p.code)}
            >
              {p.label}
            </Button>
          );
        })}
        {platforms.length > 0 && (
          <Button
            type="button"
            size="sm"
            variant="ghost"
            className="h-6 px-2 text-[11px] text-muted-foreground"
            onClick={() => {
              setPage(1);
              setPlatforms([]);
              localStorage.setItem(STORAGE_KEY, JSON.stringify([]));
            }}
          >
            Clear
          </Button>
        )}
      </div>

      <div className="min-h-0 flex-1 overflow-auto">
        {message && <p className="py-4 text-sm text-muted-foreground">{message}</p>}

        {!message && !isLoading && (results ?? []).length === 0 && (
          <p className="py-4 text-sm text-muted-foreground">
            {platforms.length > 0
              ? "Nothing here for the platforms you picked."
              : active.empty}
          </p>
        )}

        {!message && (
          <ul className="grid grid-cols-2 gap-2 @sm:grid-cols-3 @lg:grid-cols-4">
            {(results ?? []).map((hit) => {
              const cover = igdbCover(hit.coverImageId, "t_cover_big");
              const added = owned.has(hit.igdbId);
              const released = releaseLabel(hit.releasedAt);
              return (
                <li key={hit.igdbId} className="flex flex-col gap-1">
                  <div className="relative overflow-hidden rounded-md bg-muted">
                    {cover ? (
                      <img
                        src={cover}
                        alt=""
                        loading="lazy"
                        className="aspect-[3/4] w-full object-cover"
                      />
                    ) : (
                      <span className="flex aspect-[3/4] w-full items-center justify-center">
                        <ImageOff className="size-5 text-muted-foreground" />
                      </span>
                    )}
                    {/* IGDB's critic score is 0–100, so it shows as a whole
                        number — deliberately not rescaled to TMDB's 0–10. */}
                    {hit.igdbRating != null && (
                      <span className="absolute left-1 top-1 inline-flex items-center gap-0.5 rounded bg-black/70 px-1 py-0.5 text-[10px] font-medium text-white">
                        <Star className="size-2.5 fill-amber-400 text-amber-400" aria-hidden />
                        {Math.round(hit.igdbRating)}
                      </span>
                    )}
                  </div>

                  <p className="truncate text-xs font-medium" title={hit.name}>
                    {hit.name}
                  </p>
                  <p className="flex items-center gap-1 truncate text-[11px] text-muted-foreground">
                    <CalendarDays className="size-3 shrink-0" aria-hidden />
                    <span className="truncate">{released ?? "TBA"}</span>
                  </p>

                  <Button
                    size="sm"
                    variant={added ? "outline" : "default"}
                    className="h-7 w-full text-xs"
                    disabled={added || createGame.isPending}
                    onClick={() => add(hit)}
                  >
                    {added ? (
                      <>
                        <Check className="size-3.5" />
                        In library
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

      <p className="text-[11px] text-muted-foreground">Data from IGDB</p>
    </div>
  );
}
