import type { LookupValue } from "./lookup";

// Mirrors backend com.dashboard.modules.watching DTOs.
// Status codes live in the watch_status table; fetch them with useWatchStatuses().
export type WatchStatus = string;

/**
 * The two media types, matching the backend constants and the media_type check
 * constraint. Unlike statuses these are branched on in code — only a series has
 * episode progress — so they are constants rather than a lookup table.
 */
export const MEDIA_MOVIE = "MOVIE";
export const MEDIA_TV = "TV";
export type MediaType = typeof MEDIA_MOVIE | typeof MEDIA_TV;

export interface WatchItem {
  id: number;
  title: string;
  mediaType: MediaType;
  status: WatchStatus;
  tmdbId: number | null;
  posterPath: string | null;
  releaseYear: number | null;
  overview: string | null;
  rating: number | null;
  season: number | null;
  episode: number | null;
  totalSeasons: number | null;
  startedAt: string | null;
  endedAt: string | null;
  notes: string | null;
}

export interface WatchItemRequest {
  title: string;
  mediaType: MediaType;
  status: WatchStatus;
  tmdbId?: number | null;
  posterPath?: string | null;
  releaseYear?: number | null;
  overview?: string | null;
  rating?: number | null;
  season?: number | null;
  episode?: number | null;
  totalSeasons?: number | null;
  startedAt?: string | null;
  endedAt?: string | null;
  notes?: string | null;
}

/** One TMDB search hit, already normalised across films and series. */
export interface MediaSearchResult {
  tmdbId: number;
  mediaType: MediaType;
  title: string;
  releaseYear?: number;
  posterPath?: string;
  overview?: string;
}

/** Items in this status are the ones showing episode progress. */
export const STATUS_WATCHING = "WATCHING";

/**
 * Watch statuses carry an extra column: endDateLabel names the status's end
 * date ("Finished", "Dropped") and is absent for statuses that have none.
 */
export interface WatchStatusValue extends LookupValue {
  endDateLabel?: string;
}
