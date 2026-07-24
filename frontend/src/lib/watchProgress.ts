import { watchItemToRequest } from "@/api/watching";
import type { WatchItem, WatchItemRequest } from "@/api/types/watching";
import { STATUS_FINISHED } from "@/api/types/watching";

/**
 * Episode progress rules, shared by the Watchlist and Now Watching widgets so
 * the "+1 episode" button means exactly the same thing in both places.
 */

/** Episodes in the given season, if TMDB gave us a count for it. */
export function episodesIn(item: WatchItem, season: number | null): number | null {
  if (season === null || !item.seasonEpisodeCounts) return null;
  return item.seasonEpisodeCounts[season] ?? null;
}

/** "S2 · E5 of 10", falling back to "E5" when the season's length is unknown. */
export function progressLabel(item: WatchItem): string | null {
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
 * At the last episode of the last known season there's nowhere for "+1" to go.
 * Unknown counts never block it — better to let the user keep clicking than to
 * guess a series has ended.
 */
export function atFinalEpisode(item: WatchItem): boolean {
  if (item.season === null || item.episode === null || item.totalSeasons === null) return false;
  const inSeason = episodesIn(item, item.season);
  return inSeason !== null && item.season >= item.totalSeasons && item.episode >= inSeason;
}

/** Today as yyyy-MM-dd in local time, matching what a date input submits. */
function todayIso(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/**
 * The request for "I watched one more episode".
 *
 * Rolls into the next season when TMDB's per-season counts say this one has
 * ended and another follows; without those counts it just bumps the episode,
 * since the app can't know where a season ends.
 *
 * Landing on the very last episode also marks the show Finished — but **only
 * when TMDB says the series has actually ended**. Season counts reflect what
 * has *aired*, so a returning series reaching its latest episode is caught up,
 * not finished, and auto-filing it away would bury something still in progress.
 */
export function nextEpisodeRequest(item: WatchItem): WatchItemRequest {
  const season = item.season ?? 1;
  const episode = item.episode ?? 0;
  const inSeason = episodesIn(item, season);
  const rollOver =
    inSeason !== null &&
    episode >= inSeason &&
    item.totalSeasons !== null &&
    season < item.totalSeasons;

  const nextSeason = rollOver ? season + 1 : season;
  const nextEpisode = rollOver ? 1 : episode + 1;

  const request: WatchItemRequest = {
    ...watchItemToRequest(item),
    season: nextSeason,
    episode: nextEpisode,
  };

  const finalSeason = item.totalSeasons !== null && nextSeason >= item.totalSeasons;
  const episodesInNext = item.seasonEpisodeCounts?.[nextSeason] ?? null;
  const finished =
    item.seriesEnded === true &&
    finalSeason &&
    episodesInNext !== null &&
    nextEpisode >= episodesInNext;

  if (finished) {
    request.status = STATUS_FINISHED;
    // Finished is a status that names an end date, so it gets one.
    request.endedAt = item.endedAt ?? todayIso();
  }
  return request;
}
