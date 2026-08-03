import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type {
  Goal,
  GoalProgress,
  GoalProgressRequest,
  GoalRequest,
  GoalSubtask,
  GoalSubtaskRequest,
} from "./types/goals";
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

export function useGoalSubtasks(goalId: number | null) {
  return useQuery({
    queryKey: [...GOALS_KEY, goalId, "subtasks"],
    queryFn: () => api<GoalSubtask[]>(`/api/goals/${goalId}/subtasks`),
    enabled: goalId !== null,
  });
}

/**
 * Ticking a subtask changes the parent goal's derived progress, so subtask
 * mutations invalidate the goal list as well as the checklist. The goal key is
 * a prefix of the per-goal progress key, so this also refreshes the trend
 * chart — which the backend now writes a point to whenever the derived value
 * moves.
 */
function useInvalidateSubtasks() {
  const queryClient = useQueryClient();
  return (goalId: number) => {
    queryClient.invalidateQueries({ queryKey: [...GOALS_KEY, goalId, "subtasks"] });
    queryClient.invalidateQueries({ queryKey: GOALS_KEY });
  };
}

export function useAddGoalSubtask() {
  const invalidate = useInvalidateSubtasks();
  return useMutation({
    mutationFn: ({ goalId, request }: { goalId: number; request: GoalSubtaskRequest }) =>
      api<GoalSubtask>(`/api/goals/${goalId}/subtasks`, {
        method: "POST",
        body: JSON.stringify(request),
      }),
    onSuccess: (_data, { goalId }) => invalidate(goalId),
  });
}

export function useUpdateGoalSubtask() {
  const invalidate = useInvalidateSubtasks();
  return useMutation({
    mutationFn: ({
      goalId,
      subtaskId,
      request,
    }: {
      goalId: number;
      subtaskId: number;
      request: GoalSubtaskRequest;
    }) =>
      api<GoalSubtask>(`/api/goals/${goalId}/subtasks/${subtaskId}`, {
        method: "PUT",
        body: JSON.stringify(request),
      }),
    onSuccess: (_data, { goalId }) => invalidate(goalId),
  });
}

export function useDeleteGoalSubtask() {
  const invalidate = useInvalidateSubtasks();
  return useMutation({
    mutationFn: ({ goalId, subtaskId }: { goalId: number; subtaskId: number }) =>
      api<void>(`/api/goals/${goalId}/subtasks/${subtaskId}`, { method: "DELETE" }),
    onSuccess: (_data, { goalId }) => invalidate(goalId),
  });
}
