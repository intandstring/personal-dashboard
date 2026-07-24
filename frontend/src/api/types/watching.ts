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

/** season number -> episode count, from TMDB; drives "E5 of 10" and rollover. */
export type SeasonEpisodeCounts = Record<number, number>;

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
  /** TMDB community score 0–10; distinct from the user's own rating. */
  tmdbRating: number | null;
  season: number | null;
  episode: number | null;
  totalSeasons: number | null;
  seasonEpisodeCounts: SeasonEpisodeCounts | null;
  /** Whether TMDB says the series has finished airing; null when unknown. */
  seriesEnded: boolean | null;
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
  tmdbRating?: number | null;
  season?: number | null;
  episode?: number | null;
  totalSeasons?: number | null;
  seasonEpisodeCounts?: SeasonEpisodeCounts | null;
  seriesEnded?: boolean | null;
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
  /** TMDB community score 0–10; absent when the title is unrated. */
  voteAverage?: number;
}

/** Season count plus per-season episode counts for a picked series. */
export interface SeriesInfo {
  totalSeasons: number | null;
  episodeCounts: SeasonEpisodeCounts;
  seriesEnded: boolean | null;
}

/** One streaming service a title is available on, for "where to watch". */
export interface WatchProvider {
  name: string;
  logoPath?: string;
}

/**
 * The discovery feeds the Discover widget offers as tabs. Constants rather than
 * a lookup table: each is a different TMDB endpoint, so a database row could
 * never supply the query behind it (mirrors the backend's WatchFeed).
 */
export const FEED_TRENDING = "TRENDING";
export const FEED_TOP_RATED = "TOP_RATED";
export type WatchFeed = typeof FEED_TRENDING | typeof FEED_TOP_RATED;

/** Items in this status are the ones showing episode progress. */
export const STATUS_WATCHING = "WATCHING";
/** Where a series lands once its final episode is watched. */
export const STATUS_FINISHED = "FINISHED";

/**
 * Watch statuses carry an extra column: endDateLabel names the status's end
 * date ("Finished", "Dropped") and is absent for statuses that have none.
 */
export interface WatchStatusValue extends LookupValue {
  endDateLabel?: string;
}
