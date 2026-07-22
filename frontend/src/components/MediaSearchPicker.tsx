import { useEffect, useState } from "react";
import { ImageOff, Loader2 } from "lucide-react";
import { ApiError } from "@/api/client";
import { Input } from "@/components/ui/input";

/**
 * One row in the picker. Deliberately module-agnostic — the Watchlist maps a
 * TMDB hit into this and the Game Library maps an IGDB one, so neither module
 * imports the other.
 */
export interface SearchPickerResult {
  key: string;
  title: string;
  /** Year, platform, whatever identifies this hit among near-duplicates. */
  subtitle?: string;
  imageUrl?: string | null;
}

/**
 * Shared "search an external catalogue and pick a result" control, lifted from
 * the weather widget's city picker. Owns nothing but its input text: the query
 * is debounced here and handed up, so the caller's query hook decides what a
 * search costs.
 */
export function MediaSearchPicker({
  placeholder,
  attribution,
  results,
  isFetching,
  error,
  onSearch,
  onPick,
}: {
  placeholder: string;
  /** Licence-required credit, e.g. "Data from TMDB". */
  attribution: string;
  results: SearchPickerResult[] | undefined;
  isFetching: boolean;
  error: unknown;
  onSearch: (query: string) => void;
  onPick: (key: string) => void;
}) {
  const [query, setQuery] = useState("");
  const [debounced, setDebounced] = useState("");

  useEffect(() => {
    const t = setTimeout(() => setDebounced(query), 300);
    return () => clearTimeout(t);
  }, [query]);

  useEffect(() => {
    onSearch(debounced);
    // onSearch is a setState from the caller; re-running on its identity would
    // loop. The debounced text is the only real input.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [debounced]);

  const searching = debounced.trim().length >= 2;
  // A missing API key is a 503 with a message worth showing verbatim — it tells
  // the user exactly which setting to add. Anything else stays generic.
  const message =
    error instanceof ApiError && error.status === 503
      ? error.message
      : error
        ? "Search is unavailable right now."
        : null;

  return (
    <div className="flex flex-col gap-1.5">
      <div className="relative">
        <Input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder={placeholder}
          aria-label={placeholder}
        />
        {isFetching && (
          <Loader2 className="absolute right-2 top-1/2 size-4 -translate-y-1/2 animate-spin text-muted-foreground" />
        )}
      </div>

      {message && <p className="text-xs text-muted-foreground">{message}</p>}

      {searching && !message && (
        <div className="max-h-48 overflow-auto rounded-md border">
          {(results ?? []).map((r) => (
            <button
              key={r.key}
              type="button"
              onClick={() => onPick(r.key)}
              className="flex w-full items-center gap-2 px-2 py-1.5 text-left hover:bg-accent"
            >
              {r.imageUrl ? (
                <img
                  src={r.imageUrl}
                  alt=""
                  loading="lazy"
                  className="h-12 w-8 shrink-0 rounded-sm object-cover"
                />
              ) : (
                <span className="flex h-12 w-8 shrink-0 items-center justify-center rounded-sm bg-muted">
                  <ImageOff className="size-3.5 text-muted-foreground" />
                </span>
              )}
              <span className="min-w-0">
                <span className="block truncate text-sm">{r.title}</span>
                {r.subtitle && (
                  <span className="block truncate text-xs text-muted-foreground">{r.subtitle}</span>
                )}
              </span>
            </button>
          ))}
          {!isFetching && results?.length === 0 && (
            <p className="px-2 py-3 text-center text-sm text-muted-foreground">
              Nothing found for “{debounced.trim()}”.
            </p>
          )}
        </div>
      )}

      <p className="text-[11px] text-muted-foreground">{attribution}</p>
    </div>
  );
}
