import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { PagedResult } from "./types/page";
import type {
  MediaSearchResult,
  MediaType,
  SeriesInfo,
  WatchFeed,
  WatchItem,
  WatchItemRequest,
  WatchProvider,
  WatchStatus,
  WatchStatusValue,
} from "./types/watching";

const WATCHING_KEY = ["watching"];

/** Allowed statuses, owned by the watch_status table. */
export function useWatchStatuses() {
  return useQuery({
    queryKey: ["watch-statuses"],
    queryFn: () => api<WatchStatusValue[]>("/api/watching/statuses"),
    staleTime: Infinity,
  });
}

export function useWatchItems(status?: WatchStatus) {
  return useQuery({
    queryKey: [...WATCHING_KEY, status ?? "all"],
    queryFn: () => api<WatchItem[]>(`/api/watching${status ? `?status=${status}` : ""}`),
  });
}

/**
 * TMDB title search. The caller debounces; this only fires at 2+ characters
 * (the backend rejects shorter queries anyway). The backend caches upstream
 * results for 10 minutes, so matching staleTime here keeps a re-typed query
 * from even reaching our own API.
 *
 * `retry: false` matters: with no TMDB key configured this answers 503 every
 * time, and retrying would just delay showing the user what's missing.
 */
export function useMediaSearch(query: string) {
  const trimmed = query.trim();
  return useQuery({
    queryKey: ["media-search", trimmed],
    queryFn: () =>
      api<MediaSearchResult[]>(`/api/watching/search?query=${encodeURIComponent(trimmed)}`),
    enabled: trimmed.length >= 2,
    staleTime: 10 * 60 * 1000,
    retry: false,
  });
}

/**
 * A page of one discovery feed for the Discover widget, optionally narrowed to
 * films or series. `retry: false` for the same reason as search: no key means a
 * 503 worth showing at once rather than after three silent retries.
 */
export function useWatchDiscover(feed: WatchFeed, mediaType: MediaType | null, page = 1) {
  const type = mediaType ? `&mediaType=${mediaType}` : "";
  return useQuery({
    queryKey: ["watch-discover", feed, mediaType ?? "ALL", page],
    queryFn: () =>
      api<PagedResult<MediaSearchResult>>(
        `/api/watching/discover?feed=${feed}&page=${page}${type}`,
      ),
    placeholderData: (previous) => previous,
    staleTime: 60 * 60 * 1000,
    retry: false,
  });
}

/**
 * Where a title streams, in the server's configured region. Only enabled for a
 * saved item with a TMDB id; best-effort, so it stays quiet when unconfigured.
 */
export function useWatchProviders(mediaType: MediaType | undefined, tmdbId: number | null) {
  return useQuery({
    queryKey: ["watch-providers", mediaType, tmdbId],
    queryFn: () => api<WatchProvider[]>(`/api/watching/${mediaType}/${tmdbId}/providers`),
    enabled: !!mediaType && tmdbId != null,
    staleTime: 60 * 60 * 1000,
    retry: false,
  });
}

/**
 * Season count and per-season episode counts for a picked series; best-effort,
 * so failures fall back to "unknown" rather than blocking the pick.
 */
export async function fetchSeriesInfo(tmdbId: number): Promise<SeriesInfo> {
  try {
    return await api<SeriesInfo>(`/api/watching/series/${tmdbId}/seasons`);
  } catch {
    return { totalSeasons: null, episodeCounts: {}, seriesEnded: null };
  }
}

function useInvalidateWatching() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: WATCHING_KEY });
}

export function useCreateWatchItem() {
  const invalidate = useInvalidateWatching();
  return useMutation({
    mutationFn: (request: WatchItemRequest) =>
      api<WatchItem>("/api/watching", { method: "POST", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useUpdateWatchItem() {
  const invalidate = useInvalidateWatching();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: WatchItemRequest }) =>
      api<WatchItem>(`/api/watching/${id}`, { method: "PUT", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useDeleteWatchItem() {
  const invalidate = useInvalidateWatching();
  return useMutation({
    mutationFn: (id: number) => api<void>(`/api/watching/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}

export function watchItemToRequest(item: WatchItem): WatchItemRequest {
  return {
    title: item.title,
    mediaType: item.mediaType,
    status: item.status,
    tmdbId: item.tmdbId,
    posterPath: item.posterPath,
    releaseYear: item.releaseYear,
    overview: item.overview,
    rating: item.rating,
    tmdbRating: item.tmdbRating,
    season: item.season,
    episode: item.episode,
    totalSeasons: item.totalSeasons,
    seasonEpisodeCounts: item.seasonEpisodeCounts,
    seriesEnded: item.seriesEnded,
    startedAt: item.startedAt,
    endedAt: item.endedAt,
    notes: item.notes,
  };
}
