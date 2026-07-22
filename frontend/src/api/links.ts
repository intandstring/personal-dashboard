import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { Link, LinkRequest, Tag } from "./types/links";

const LINKS_KEY = ["links"];
const TAGS_KEY = ["tags"];

export function useLinks() {
  return useQuery({
    queryKey: LINKS_KEY,
    queryFn: () => api<Link[]>("/api/links"),
  });
}

/** All tags, for the link form's autocomplete. */
export function useTags() {
  return useQuery({
    queryKey: TAGS_KEY,
    queryFn: () => api<Tag[]>("/api/tags"),
    staleTime: 60_000,
  });
}

/** A saved link may mint new tags, so both caches must refresh. */
function useInvalidateLinks() {
  const queryClient = useQueryClient();
  return () => {
    queryClient.invalidateQueries({ queryKey: LINKS_KEY });
    queryClient.invalidateQueries({ queryKey: TAGS_KEY });
  };
}

export function useCreateLink() {
  const invalidate = useInvalidateLinks();
  return useMutation({
    mutationFn: (request: LinkRequest) =>
      api<Link>("/api/links", { method: "POST", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useUpdateLink() {
  const invalidate = useInvalidateLinks();
  return useMutation({
    mutationFn: ({ id, request }: { id: number; request: LinkRequest }) =>
      api<Link>(`/api/links/${id}`, { method: "PUT", body: JSON.stringify(request) }),
    onSuccess: invalidate,
  });
}

export function useDeleteLink() {
  const invalidate = useInvalidateLinks();
  return useMutation({
    mutationFn: (id: number) => api<void>(`/api/links/${id}`, { method: "DELETE" }),
    onSuccess: invalidate,
  });
}
