import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type {
  MediaSearchResult,
  WatchItem,
  WatchItemRequest,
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

/** Season count for a picked series; best-effort, so failures are swallowed. */
export async function fetchSeasonCount(tmdbId: number): Promise<number | null> {
  try {
    const result = await api<{ totalSeasons: number | null }>(
      `/api/watching/series/${tmdbId}/seasons`,
    );
    return result.totalSeasons ?? null;
  } catch {
    return null;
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
    season: item.season,
    episode: item.episode,
    totalSeasons: item.totalSeasons,
    startedAt: item.startedAt,
    endedAt: item.endedAt,
    notes: item.notes,
  };
}
