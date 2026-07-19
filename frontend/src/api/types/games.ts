// Mirrors backend com.dashboard.modules.games DTOs
export type GameStatus = "PLAYING" | "FINISHED" | "BACKLOG" | "DROPPED";

export interface Game {
  id: number;
  title: string;
  platform: string | null;
  status: GameStatus;
  rating: number | null;
  hoursPlayed: number;
  startedAt: string | null;
  finishedAt: string | null;
  notes: string | null;
}

export interface GameRequest {
  title: string;
  platform?: string | null;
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
