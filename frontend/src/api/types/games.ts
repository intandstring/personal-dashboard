import type { LookupValue } from "./lookup";

// Mirrors backend com.dashboard.modules.games DTOs.
// Platform and status codes live in the game_platform / game_status tables;
// fetch them with useGamePlatforms() / useGameStatuses().
export type GameStatus = string;

export interface Game {
  id: number;
  title: string;
  platform: string | null;
  status: GameStatus;
  rating: number | null;
  hoursPlayed: number;
  startedAt: string | null;
  endedAt: string | null;
  notes: string | null;
  /** IGDB identity; null for a game typed in by hand. */
  igdbId: number | null;
  /** IGDB image id — build the URL with lib/artwork's igdbCover(). */
  igdbCoverId: string | null;
  /** The game's release date, not startedAt (when you started it). */
  releasedAt: string | null;
}

export interface GameRequest {
  title: string;
  platform?: string | null;
  status: GameStatus;
  rating?: number | null;
  hoursPlayed: number;
  startedAt?: string | null;
  endedAt?: string | null;
  notes?: string | null;
  igdbId?: number | null;
  igdbCoverId?: string | null;
  releasedAt?: string | null;
}

/** One IGDB search hit, normalised for the Add-game dialog. */
export interface GameSearchResult {
  igdbId: number;
  name: string;
  releasedAt?: string;
  coverImageId?: string;
  /** One of our platform codes, resolved from IGDB's slugs; absent if unmatched. */
  platformCode?: string;
}

/** Games in this status are what the Now Playing widget lists. */
export const STATUS_PLAYING = "PLAYING";

/**
 * Game statuses carry an extra column: endDateLabel names the status's end date
 * ("Finished", "Dropped") and is absent for statuses that have none.
 */
export interface GameStatusValue extends LookupValue {
  endDateLabel?: string;
}
