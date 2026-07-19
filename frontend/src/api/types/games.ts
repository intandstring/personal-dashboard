// Mirrors backend com.dashboard.modules.games DTOs
export type GameStatus = "PLAYING" | "FINISHED" | "BACKLOG" | "DROPPED";

export type GamePlatform = "SWITCH_2" | "PC" | "PS5" | "XBOX" | "QUEST_3";

export interface Game {
  id: number;
  title: string;
  platform: GamePlatform | null;
  status: GameStatus;
  rating: number | null;
  hoursPlayed: number;
  startedAt: string | null;
  finishedAt: string | null;
  notes: string | null;
}

export interface GameRequest {
  title: string;
  platform?: GamePlatform | null;
  status: GameStatus;
  rating?: number | null;
  hoursPlayed: number;
  startedAt?: string | null;
  finishedAt?: string | null;
  notes?: string | null;
}

export const GAME_STATUSES: GameStatus[] = ["PLAYING", "FINISHED", "BACKLOG", "DROPPED"];

export const GAME_STATUS_LABELS: Record<GameStatus, string> = {
  PLAYING: "Playing",
  FINISHED: "Finished",
  BACKLOG: "Backlog",
  DROPPED: "Dropped",
};

/** Mirrors backend GamePlatform; keep both lists in step when adding one. */
export const GAME_PLATFORMS: GamePlatform[] = ["SWITCH_2", "PC", "PS5", "XBOX", "QUEST_3"];

export const GAME_PLATFORM_LABELS: Record<GamePlatform, string> = {
  SWITCH_2: "Switch 2",
  PC: "PC",
  PS5: "PS5",
  XBOX: "Xbox",
  QUEST_3: "Quest 3",
};
