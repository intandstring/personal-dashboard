import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type {
  Game,
  GameFeed,
  GameRequest,
  GameSearchResult,
  GameStatus,
  GameStatusValue,
} from "./types/games";
import type { LookupValue } from "./types/lookup";
import type { PagedResult } from "./types/page";

const GAMES_KEY = ["games"];

/** Allowed platforms, owned by the game_platform table. */
export function useGamePlatforms() {
  return useQuery({
    queryKey: ["game-platforms"],
    queryFn: () => api<LookupValue[]>("/api/games/platforms"),
    staleTime: Infinity,
  });
}

/** Allowed statuses, owned by the game_status table. */
export function useGameStatuses() {
  return useQuery({
    queryKey: ["game-statuses"],
    queryFn: () => api<GameStatusValue[]>("/api/games/statuses"),
    staleTime: Infinity,
  });
}

export function useGames(status?: GameStatus) {
  return useQuery({
    queryKey: [...GAMES_KEY, status ?? "all"],
    queryFn: () => api<Game[]>(`/api/games${status ? `?status=${status}` : ""}`),
  });
}

/**
 * IGDB catalogue search for the Add-game dialog. The caller debounces; this
 * only fires at 2+ characters (the backend rejects shorter queries anyway).
 * The backend caches upstream results for 10 minutes, so matching staleTime
 * here keeps a re-typed query from even reaching our own API.
 *
 * `retry: false` matters: with no IGDB credentials this answers 503 every
 * time, and retrying would just delay showing the user what's missing.
 */
export function useGameSearch(query: string) {
  const trimmed = query.trim();
  return useQuery({
    queryKey: ["game-search", trimmed],
    queryFn: () =>
      api<GameSearchResult[]>(`/api/games/search?query=${encodeURIComponent(trimmed)}`),
    enabled: trimmed.length >= 2,
    staleTime: 10 * 60 * 1000,
    retry: false,
  });
}

/**
 * Time-to-beat for a picked game; best-effort, so failures are swallowed and
 * the pick simply fills in without an hours figure.
 */
/**
 * One IGDB discovery feed for the Playing Next widget. The backend caches each
 * feed for hours, so the long staleTime here just avoids a pointless round trip
 * when the tab is switched back and forth. `retry: false` for the same reason
 * as search: no credentials means a 503 worth showing immediately.
 */
export function useGameDiscover(feed: GameFeed, platforms: string[] = [], page = 1) {
  // Sorted so the same selection always produces the same key and URL,
  // matching how the backend keys its own cache.
  const codes = [...platforms].sort();
  const query = codes.map((c) => `&platforms=${encodeURIComponent(c)}`).join("");
  return useQuery({
    queryKey: ["game-discover", feed, codes.join(","), page],
    queryFn: () =>
      api<PagedResult<GameSearchResult>>(
        `/api/games/discover?feed=${feed}&page=${page}${query}`,
      ),
    // The backend holds every page from one upstream fetch, so paging back and
    // forth is free; keeping previous data stops the grid flashing empty.
    placeholderData: (previous) => previous,
    staleTime: 60 * 60 * 1000,
    retry: false,
  });
}

export async function fetchTimeToBeat(igdbId: number): Promise<number | null> {
  try {
    const result = await api<{ hoursToBeat: number | null }>(`/api/games/time-to-beat/${igdbId}`);
    return result.hoursToBeat ?? null;
  } catch {
    return null;
  }
}

function useInvalidateGames() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: GAMES_KEY });
}

export function useCreateGame() {
  const invalidate = useInvalidateGames();
  return useMutation({
    mutationFn: (request: GameRequest) =>
      api<Game>("/api/games", { method: "POST", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useUpdateGame() {
  const invalidate = useInvalidateGames();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: GameRequest }) =>
      api<Game>(`/api/games/${id}`, { method: "PUT", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useDeleteGame() {
  const invalidate = useInvalidateGames();
  return useMutation({
    mutationFn: (id: number) => api<void>(`/api/games/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}

export function gameToRequest(game: Game): GameRequest {
  return {
    title: game.title,
    platform: game.platform,
    status: game.status,
    rating: game.rating,
    hoursPlayed: game.hoursPlayed,
    startedAt: game.startedAt,
    endedAt: game.endedAt,
    notes: game.notes,
    igdbId: game.igdbId,
    igdbCoverId: game.igdbCoverId,
    releasedAt: game.releasedAt,
    igdbRating: game.igdbRating,
    developer: game.developer,
    hoursToBeat: game.hoursToBeat,
  };
}
