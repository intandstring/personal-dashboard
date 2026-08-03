import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { PlannerCategoryValue, PlannerEvent, PlannerEventRequest } from "./types/planner";

const EVENTS_KEY = ["planner-events"];

/** Allowed categories, owned by the planner_category table. */
export function usePlannerCategories() {
  return useQuery({
    queryKey: ["planner-categories"],
    queryFn: () => api<PlannerCategoryValue[]>("/api/planner/categories"),
    staleTime: Infinity,
  });
}

export function usePlannerEvents(from: string | null, to: string | null) {
  return useQuery({
    queryKey: [...EVENTS_KEY, from, to],
    queryFn: () => api<PlannerEvent[]>(`/api/planner/events?from=${from}&to=${to}`),
    enabled: from !== null && to !== null,
  });
}

/**
 * Every event on the calendar, agenda-ordered by the server. Shares EVENTS_KEY
 * with the ranged query so a create/update/delete invalidates both.
 */
export function useAllPlannerEvents() {
  return useQuery({
    queryKey: [...EVENTS_KEY, "all"],
    queryFn: () => api<PlannerEvent[]>("/api/planner/events"),
  });
}

function useInvalidateEvents() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: EVENTS_KEY });
}

export function useCreatePlannerEvent() {
  const invalidate = useInvalidateEvents();
  return useMutation({
    mutationFn: (request: PlannerEventRequest) =>
      api<PlannerEvent>("/api/planner/events", {
        method: "POST",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useUpdatePlannerEvent() {
  const invalidate = useInvalidateEvents();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: PlannerEventRequest }) =>
      api<PlannerEvent>(`/api/planner/events/${id}`, {
        method: "PUT",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useDeletePlannerEvent() {
  const invalidate = useInvalidateEvents();
  return useMutation({
    mutationFn: (id: number) =>
      api<void>(`/api/planner/events/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}
