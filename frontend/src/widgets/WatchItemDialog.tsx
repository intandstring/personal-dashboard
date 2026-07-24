import { useState } from "react";
import { Star } from "lucide-react";
import {
  fetchSeriesInfo,
  useCreateWatchItem,
  useDeleteWatchItem,
  useMediaSearch,
  useUpdateWatchItem,
  useWatchProviders,
  useWatchStatuses,
} from "@/api/watching";
import type {
  MediaSearchResult,
  MediaType,
  SeasonEpisodeCounts,
  WatchItem,
  WatchItemRequest,
} from "@/api/types/watching";
import { MEDIA_MOVIE, MEDIA_TV } from "@/api/types/watching";
import { defaultCode } from "@/api/types/lookup";
import { tmdbPoster, tmdbProviderLogo } from "@/lib/artwork";
import { MediaSearchPicker } from "@/components/MediaSearchPicker";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";

export interface WatchDialogState {
  open: boolean;
  item: WatchItem | null;
}

export const WATCH_DIALOG_CLOSED: WatchDialogState = { open: false, item: null };

/** Blank rather than 0 in a number field, so an empty box means "unset". */
function numberValue(n: number | null): string {
  return n === null || n === undefined ? "" : String(n);
}

function parseNumber(raw: string): number | null {
  const trimmed = raw.trim();
  if (trimmed === "") return null;
  const n = Number(trimmed);
  return Number.isFinite(n) ? n : null;
}

export function WatchItemDialog({
  dialog,
  onClose,
}: {
  dialog: WatchDialogState;
  onClose: () => void;
}) {
  const createItem = useCreateWatchItem();
  const updateItem = useUpdateWatchItem();
  const deleteItem = useDeleteWatchItem();
  const { data: statuses } = useWatchStatuses();
  const defaultStatus = defaultCode(statuses);

  const editing = dialog.item;

  const [title, setTitle] = useState("");
  const [mediaType, setMediaType] = useState<MediaType>(MEDIA_MOVIE);
  const [status, setStatus] = useState("");
  const [tmdbId, setTmdbId] = useState<number | null>(null);
  const [posterPath, setPosterPath] = useState<string | null>(null);
  const [releaseYear, setReleaseYear] = useState("");
  const [overview, setOverview] = useState<string | null>(null);
  const [rating, setRating] = useState("");
  const [tmdbRating, setTmdbRating] = useState<number | null>(null);
  const [season, setSeason] = useState("");
  const [episode, setEpisode] = useState("");
  const [totalSeasons, setTotalSeasons] = useState<number | null>(null);
  const [seasonEpisodeCounts, setSeasonEpisodeCounts] = useState<SeasonEpisodeCounts | null>(null);
  const [seriesEnded, setSeriesEnded] = useState<boolean | null>(null);
  const [startedAt, setStartedAt] = useState("");
  const [endedAt, setEndedAt] = useState("");
  const [notes, setNotes] = useState("");
  const [lastKey, setLastKey] = useState("");

  // Search text lives here so the picker stays uncontrolled by the form.
  const [query, setQuery] = useState("");
  const { data: results, isFetching, error } = useMediaSearch(query);

  // Re-seed form state each time the dialog opens for a different target.
  // Statuses arrive asynchronously, so key on the default too.
  // Closing clears the seed key, so reopening — even to add another title —
  // always re-seeds instead of keeping the last one's typed-in values.
  if (!dialog.open && lastKey !== "") setLastKey("");
  const key = `${dialog.open}-${editing?.id ?? "new"}-${defaultStatus}`;
  if (dialog.open && key !== lastKey) {
    setLastKey(key);
    setTitle(editing?.title ?? "");
    setMediaType(editing?.mediaType ?? MEDIA_MOVIE);
    setStatus(editing?.status ?? defaultStatus);
    setTmdbId(editing?.tmdbId ?? null);
    setPosterPath(editing?.posterPath ?? null);
    setReleaseYear(numberValue(editing?.releaseYear ?? null));
    setOverview(editing?.overview ?? null);
    setRating(numberValue(editing?.rating ?? null));
    setTmdbRating(editing?.tmdbRating ?? null);
    setSeason(numberValue(editing?.season ?? null));
    setEpisode(numberValue(editing?.episode ?? null));
    setTotalSeasons(editing?.totalSeasons ?? null);
    setSeasonEpisodeCounts(editing?.seasonEpisodeCounts ?? null);
    setSeriesEnded(editing?.seriesEnded ?? null);
    setStartedAt(editing?.startedAt ?? "");
    setEndedAt(editing?.endedAt ?? "");
    setNotes(editing?.notes ?? "");
    setQuery("");
  }

  /**
   * Picking a search result fills the form and leaves every field editable —
   * TMDB's title isn't always the one you'd file it under. The season count is
   * a second request, so it lands slightly later and is best-effort.
   */
  const pick = (hit: MediaSearchResult) => {
    setTitle(hit.title);
    setMediaType(hit.mediaType);
    setTmdbId(hit.tmdbId);
    setPosterPath(hit.posterPath ?? null);
    setReleaseYear(numberValue(hit.releaseYear ?? null));
    setOverview(hit.overview ?? null);
    setTmdbRating(hit.voteAverage ?? null);
    setTotalSeasons(null);
    setSeasonEpisodeCounts(null);
    setSeriesEnded(null);
    if (hit.mediaType === MEDIA_TV) {
      // Season count and per-season episode counts land slightly later; both
      // are best-effort, so a failure just leaves them blank.
      fetchSeriesInfo(hit.tmdbId).then((info) => {
        setTotalSeasons(info.totalSeasons);
        setSeasonEpisodeCounts(info.episodeCounts);
        setSeriesEnded(info.seriesEnded);
      });
    } else {
      setSeason("");
      setEpisode("");
    }
  };

  // Switching to a film clears progress: the API rejects it, and silently
  // dropping it at save time would look like the numbers were forgotten.
  const changeMediaType = (next: MediaType) => {
    setMediaType(next);
    if (next === MEDIA_MOVIE) {
      setSeason("");
      setEpisode("");
      setTotalSeasons(null);
      setSeasonEpisodeCounts(null);
      setSeriesEnded(null);
    }
  };

  const isSeries = mediaType === MEDIA_TV;
  const endDateLabel = (statuses ?? []).find((s) => s.code === status)?.endDateLabel;
  const pending = createItem.isPending || updateItem.isPending || deleteItem.isPending;

  // Where it streams — only for a saved title with a TMDB identity, since
  // availability is looked up by TMDB id. Best-effort: quiet when unconfigured.
  const { data: providers } = useWatchProviders(editing?.mediaType, editing?.tmdbId ?? null);

  const save = () => {
    const request: WatchItemRequest = {
      title: title.trim(),
      mediaType,
      status,
      tmdbId,
      posterPath,
      releaseYear: parseNumber(releaseYear),
      overview,
      rating: parseNumber(rating),
      tmdbRating,
      season: isSeries ? parseNumber(season) : null,
      episode: isSeries ? parseNumber(episode) : null,
      totalSeasons: isSeries ? totalSeasons : null,
      seasonEpisodeCounts: isSeries ? seasonEpisodeCounts : null,
      seriesEnded: isSeries ? seriesEnded : null,
      startedAt: startedAt || null,
      // An end date only belongs on a status that names one.
      endedAt: endDateLabel ? endedAt || null : null,
      notes: notes.trim() || null,
    };
    const action = editing
      ? updateItem.mutateAsync({ id: editing.id, request })
      : createItem.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing && confirm(`Remove “${editing.title}” from your list?`)) {
      deleteItem.mutateAsync(editing.id).then(onClose);
    }
  };

  const poster = tmdbPoster(posterPath, "w185");

  return (
    <Dialog open={dialog.open} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit" : "Add to watchlist"}</DialogTitle>
        </DialogHeader>

        <div className="grid max-h-[70vh] gap-4 overflow-y-auto">
          {/* Search only helps when adding: an existing row already has its
              TMDB identity, and re-pointing it would break the uniqueness rule. */}
          {!editing && (
            <div className="grid gap-2">
              <Label>Search</Label>
              <MediaSearchPicker
                placeholder="Search films and series…"
                attribution="Data from TMDB"
                results={(results ?? []).map((r) => ({
                  key: `${r.mediaType}-${r.tmdbId}`,
                  title: r.title,
                  subtitle: [r.mediaType === MEDIA_TV ? "Series" : "Film", r.releaseYear]
                    .filter(Boolean)
                    .join(" · "),
                  imageUrl: tmdbPoster(r.posterPath, "w92"),
                }))}
                isFetching={isFetching}
                error={error}
                onSearch={setQuery}
                onPick={(key) => {
                  const hit = (results ?? []).find(
                    (r) => `${r.mediaType}-${r.tmdbId}` === key,
                  );
                  if (hit) pick(hit);
                }}
              />
              <p className="text-xs text-muted-foreground">…or just fill it in below.</p>
            </div>
          )}

          <div className="flex gap-3">
            {poster && (
              <img
                src={poster}
                alt=""
                className="h-28 w-[74px] shrink-0 rounded-md object-cover"
              />
            )}
            <div className="grid min-w-0 flex-1 gap-2">
              <Label htmlFor="watch-title">Title</Label>
              <Input
                id="watch-title"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="e.g. Severance"
                maxLength={300}
              />
              <div className="flex gap-1.5">
                <Button
                  type="button"
                  size="sm"
                  variant={mediaType === MEDIA_MOVIE ? "default" : "outline"}
                  aria-pressed={mediaType === MEDIA_MOVIE}
                  onClick={() => changeMediaType(MEDIA_MOVIE)}
                >
                  Film
                </Button>
                <Button
                  type="button"
                  size="sm"
                  variant={mediaType === MEDIA_TV ? "default" : "outline"}
                  aria-pressed={mediaType === MEDIA_TV}
                  onClick={() => changeMediaType(MEDIA_TV)}
                >
                  Series
                </Button>
              </div>
            </div>
          </div>

          <div className="grid gap-2">
            <Label>Status</Label>
            <div className="flex flex-wrap gap-1.5">
              {(statuses ?? []).map((s) => (
                <Button
                  key={s.code}
                  type="button"
                  size="sm"
                  variant={status === s.code ? "default" : "outline"}
                  aria-pressed={status === s.code}
                  onClick={() => setStatus(s.code)}
                >
                  {s.label}
                </Button>
              ))}
            </div>
          </div>

          {providers && providers.length > 0 && (
            <div className="grid gap-1.5">
              <Label>Where to watch</Label>
              <div className="flex flex-wrap items-center gap-2">
                {providers.map((p) => {
                  const logo = tmdbProviderLogo(p.logoPath);
                  return (
                    <span
                      key={p.name}
                      className="inline-flex items-center gap-1.5 rounded-md border px-2 py-1 text-xs"
                      title={p.name}
                    >
                      {logo && (
                        <img src={logo} alt="" className="size-4 rounded-sm object-cover" />
                      )}
                      {p.name}
                    </span>
                  );
                })}
              </div>
              <p className="text-[11px] text-muted-foreground">Streaming data from TMDB / JustWatch.</p>
            </div>
          )}

          {isSeries && (
            <div className="grid grid-cols-2 gap-3">
              <div className="grid gap-2">
                <Label htmlFor="watch-season">
                  Season
                  {totalSeasons ? (
                    <span className="font-normal text-muted-foreground"> — of {totalSeasons}</span>
                  ) : null}
                </Label>
                <Input
                  id="watch-season"
                  inputMode="numeric"
                  value={season}
                  onChange={(e) => setSeason(e.target.value)}
                  placeholder="1"
                />
              </div>
              <div className="grid gap-2">
                <Label htmlFor="watch-episode">Episode</Label>
                <Input
                  id="watch-episode"
                  inputMode="numeric"
                  value={episode}
                  onChange={(e) => setEpisode(e.target.value)}
                  placeholder="1"
                />
              </div>
            </div>
          )}

          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="watch-year">Year</Label>
              <Input
                id="watch-year"
                inputMode="numeric"
                value={releaseYear}
                onChange={(e) => setReleaseYear(e.target.value)}
                placeholder="2022"
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="watch-rating">
                Rating<span className="font-normal text-muted-foreground"> — 1–10</span>
                {tmdbRating != null && (
                  <span className="inline-flex items-center gap-0.5 font-normal text-muted-foreground">
                    {" · "}
                    <Star className="size-3 fill-amber-400 text-amber-400" aria-hidden />
                    {tmdbRating.toFixed(1)} TMDB
                  </span>
                )}
              </Label>
              <Input
                id="watch-rating"
                inputMode="numeric"
                value={rating}
                onChange={(e) => setRating(e.target.value)}
                placeholder="8"
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="watch-started">Started</Label>
              <Input
                id="watch-started"
                type="date"
                value={startedAt}
                onChange={(e) => setStartedAt(e.target.value)}
              />
            </div>
            {/* Only a status that names an end date offers one — the label is
                the status's own word for it ("Finished", "Dropped"). */}
            {endDateLabel && (
              <div className="grid gap-2">
                <Label htmlFor="watch-ended">{endDateLabel}</Label>
                <Input
                  id="watch-ended"
                  type="date"
                  value={endedAt}
                  onChange={(e) => setEndedAt(e.target.value)}
                />
              </div>
            )}
          </div>

          <div className="grid gap-2">
            <Label htmlFor="watch-notes">Notes</Label>
            <Textarea
              id="watch-notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Anything worth remembering"
              rows={2}
            />
          </div>
        </div>

        <DialogFooter>
          {editing && (
            <Button variant="ghost" onClick={remove} disabled={pending} className="mr-auto">
              Delete
            </Button>
          )}
          <Button variant="outline" onClick={onClose} disabled={pending}>
            Cancel
          </Button>
          <Button onClick={save} disabled={pending || !title.trim() || !status}>
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
