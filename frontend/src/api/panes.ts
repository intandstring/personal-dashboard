import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { Pane } from "./types/pane";

const PANES_KEY = ["panes"];

export function usePanes() {
  return useQuery({
    queryKey: PANES_KEY,
    queryFn: () => api<Pane[]>("/api/panes"),
  });
}

/** Deleting a pane cascades its widget rows away, so the layout must refetch too. */
function useInvalidatePanes() {
  const queryClient = useQueryClient();
  return () => {
    queryClient.invalidateQueries({ queryKey: PANES_KEY });
    queryClient.invalidateQueries({ queryKey: ["layout"] });
  };
}

export function useCreatePane() {
  const invalidate = useInvalidatePanes();
  return useMutation({
    mutationFn: (name: string) =>
      api<Pane>("/api/panes", { method: "POST", body: JSON.stringify({ name }) }),
    onSuccess: invalidate,
  });
}

export function useRenamePane() {
  const invalidate = useInvalidatePanes();
  return useMutation({
    mutationFn: ({ id, name }: { id: number; name: string }) =>
      api<Pane>(`/api/panes/${id}`, { method: "PUT", body: JSON.stringify({ name }) }),
    onSuccess: invalidate,
  });
}

export function useDeletePane() {
  const invalidate = useInvalidatePanes();
  return useMutation({
    mutationFn: (id: number) => api<void>(`/api/panes/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}

/**
 * Persist a new tab order. Updates the cache optimistically so the tabs settle
 * instantly on drop, and rolls back if the request fails.
 */
export function useReorderPanes() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (orderedIds: number[]) =>
      api<Pane[]>("/api/panes/reorder", {
        method: "PUT",
        body: JSON.stringify({ orderedIds }),
      }),
    onMutate: async (orderedIds) => {
      await queryClient.cancelQueries({ queryKey: PANES_KEY });
      const previous = queryClient.getQueryData<Pane[]>(PANES_KEY);
      if (previous) {
        const byId = new Map(previous.map((p) => [p.id, p]));
        const next = orderedIds
          .map((id) => byId.get(id))
          .filter((p): p is Pane => p !== undefined);
        queryClient.setQueryData<Pane[]>(PANES_KEY, next);
      }
      return { previous };
    },
    onError: (_err, _ids, context) => {
      if (context?.previous) queryClient.setQueryData(PANES_KEY, context.previous);
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: PANES_KEY }),
  });
}
