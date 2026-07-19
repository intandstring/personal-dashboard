import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { Goal, GoalProgress, GoalProgressRequest, GoalRequest } from "./types/goals";
import type { LookupValue } from "./types/lookup";

const GOALS_KEY = ["goals"];

/** Allowed statuses, owned by the goal_status table. */
export function useGoalStatuses() {
  return useQuery({
    queryKey: ["goal-statuses"],
    queryFn: () => api<LookupValue[]>("/api/goals/statuses"),
    staleTime: Infinity,
  });
}

export function useGoals() {
  return useQuery({
    queryKey: GOALS_KEY,
    queryFn: () => api<Goal[]>("/api/goals"),
  });
}

export function useGoalProgress(goalId: number | null) {
  return useQuery({
    queryKey: [...GOALS_KEY, goalId, "progress"],
    queryFn: () => api<GoalProgress[]>(`/api/goals/${goalId}/progress`),
    enabled: goalId !== null,
  });
}

function useInvalidateGoals() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: GOALS_KEY });
}

export function useCreateGoal() {
  const invalidate = useInvalidateGoals();
  return useMutation({
    mutationFn: (request: GoalRequest) =>
      api<Goal>("/api/goals", { method: "POST", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useUpdateGoal() {
  const invalidate = useInvalidateGoals();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: GoalRequest }) =>
      api<Goal>(`/api/goals/${id}`, { method: "PUT", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useDeleteGoal() {
  const invalidate = useInvalidateGoals();
  return useMutation({
    mutationFn: (id: number) => api<void>(`/api/goals/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}

export function useLogGoalProgress() {
  const invalidate = useInvalidateGoals();
  return useMutation({
    mutationFn: ({ goalId, request }: { goalId: number; request: GoalProgressRequest }) =>
      api<GoalProgress>(`/api/goals/${goalId}/progress`, {
        method: "POST",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}
