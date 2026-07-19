import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { WidgetLayout } from "./types/layout";

const LAYOUT_KEY = ["layout"];

export function useLayout() {
  return useQuery({
    queryKey: LAYOUT_KEY,
    queryFn: () => api<WidgetLayout[]>("/api/layout"),
  });
}

export function useSaveLayout() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (entries: WidgetLayout[]) =>
      api<WidgetLayout[]>("/api/layout", {
        method: "PUT",
        body: JSON.stringify(entries),
      }),
    onSuccess: (saved) => {
      queryClient.setQueryData(LAYOUT_KEY, saved);
    },
  });
}
