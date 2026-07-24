/**
 * Local yyyy-MM-dd — matching what a native `<input type="date">` reads and
 * submits, and what the backend's date columns store. Going through
 * `Date`'s own ISO formatting would instead give UTC, which reads as the
 * previous day west of Greenwich; this stays in the caller's local time.
 */
export function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}
