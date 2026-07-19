import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { Game, GameRequest, GameStatus, GameStatusValue } from "./types/games";
import type { LookupValue } from "./types/lookup";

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
  };
}
