import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { BudgetCategoryValue, BudgetEntry, BudgetEntryRequest } from "./types/budget";

const ENTRIES_KEY = ["budget-entries"];

/** Allowed categories, owned by the budget_category table. */
export function useBudgetCategories() {
  return useQuery({
    queryKey: ["budget-categories"],
    queryFn: () => api<BudgetCategoryValue[]>("/api/budget/categories"),
    staleTime: Infinity,
  });
}

export function useBudgetEntries(from: string | null, to: string | null) {
  return useQuery({
    queryKey: [...ENTRIES_KEY, from, to],
    queryFn: () => api<BudgetEntry[]>(`/api/budget/entries?from=${from}&to=${to}`),
    enabled: from !== null && to !== null,
  });
}

function useInvalidateEntries() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: ENTRIES_KEY });
}

export function useCreateBudgetEntry() {
  const invalidate = useInvalidateEntries();
  return useMutation({
    mutationFn: (request: BudgetEntryRequest) =>
      api<BudgetEntry>("/api/budget/entries", {
        method: "POST",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useUpdateBudgetEntry() {
  const invalidate = useInvalidateEntries();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: BudgetEntryRequest }) =>
      api<BudgetEntry>(`/api/budget/entries/${id}`, {
        method: "PUT",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useDeleteBudgetEntry() {
  const invalidate = useInvalidateEntries();
  return useMutation({
    mutationFn: (id: number) =>
      api<void>(`/api/budget/entries/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}
