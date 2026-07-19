import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { Workout, WorkoutRequest } from "./types/fitness";
import type { WorkoutTypeValue } from "./types/lookup";

const WORKOUTS_KEY = ["workouts"];

/** Allowed workout types, owned by the workout_type table. */
export function useWorkoutTypes() {
  return useQuery({
    queryKey: ["workout-types"],
    queryFn: () => api<WorkoutTypeValue[]>("/api/fitness/workout-types"),
    staleTime: Infinity,
  });
}

export function useWorkouts(from: string | null, to: string | null) {
  return useQuery({
    queryKey: [...WORKOUTS_KEY, from, to],
    queryFn: () => api<Workout[]>(`/api/fitness/workouts?from=${from}&to=${to}`),
    enabled: from !== null && to !== null,
  });
}

function useInvalidateWorkouts() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: WORKOUTS_KEY });
}

export function useCreateWorkout() {
  const invalidate = useInvalidateWorkouts();
  return useMutation({
    mutationFn: (request: WorkoutRequest) =>
      api<Workout>("/api/fitness/workouts", {
        method: "POST",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useUpdateWorkout() {
  const invalidate = useInvalidateWorkouts();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: WorkoutRequest }) =>
      api<Workout>(`/api/fitness/workouts/${id}`, {
        method: "PUT",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useDeleteWorkout() {
  const invalidate = useInvalidateWorkouts();
  return useMutation({
    mutationFn: (id: number) =>
      api<void>(`/api/fitness/workouts/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}
