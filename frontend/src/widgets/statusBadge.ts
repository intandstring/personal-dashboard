// Kept in code rather than a lookup table: Tailwind only emits classes it can
// see in source, so class names stored in the database would be purged from
// the bundle. Games and watch items use their own status codes, but the four
// states they name mean the same thing in both places, so one map covers
// both — a game "Backlog" and a watch item "Watchlist" render identically.
const STATUS_BADGE: Record<string, string> = {
  PLAYING: "bg-green-500/15 text-green-700 dark:text-green-400",
  WATCHING: "bg-green-500/15 text-green-700 dark:text-green-400",
  FINISHED: "bg-blue-500/15 text-blue-700 dark:text-blue-400",
  BACKLOG: "bg-muted text-muted-foreground",
  WATCHLIST: "bg-muted text-muted-foreground",
  DROPPED: "bg-red-500/15 text-red-700 dark:text-red-400",
};

/** Tailwind classes for a status badge; an unknown code renders neutral. */
export function statusBadge(code: string): string {
  return STATUS_BADGE[code] ?? "bg-muted text-muted-foreground";
}
