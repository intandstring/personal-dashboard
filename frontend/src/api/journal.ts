import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { JournalEntry, JournalEntryRequest } from "./types/journal";

const JOURNAL_KEY = ["journal-entries"];

export function useJournalEntries() {
  return useQuery({
    queryKey: JOURNAL_KEY,
    queryFn: () => api<JournalEntry[]>("/api/journal/entries"),
  });
}

function useInvalidateJournal() {
  const queryClient = useQueryClient();
  return () => queryClient.invalidateQueries({ queryKey: JOURNAL_KEY });
}

export function useCreateJournalEntry() {
  const invalidate = useInvalidateJournal();
  return useMutation({
    mutationFn: (request: JournalEntryRequest) =>
      api<JournalEntry>("/api/journal/entries", {
        method: "POST",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useUpdateJournalEntry() {
  const invalidate = useInvalidateJournal();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: JournalEntryRequest }) =>
      api<JournalEntry>(`/api/journal/entries/${id}`, {
        method: "PUT",
        body: JSON.stringify(request),
      }),
    onSuccess: invalidate,
  });
}

export function useDeleteJournalEntry() {
  const invalidate = useInvalidateJournal();
  return useMutation({
    mutationFn: (id: number) =>
      api<void>(`/api/journal/entries/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}
