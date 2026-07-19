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
