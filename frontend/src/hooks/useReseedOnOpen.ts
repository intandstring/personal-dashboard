import { useState } from "react";

/**
 * The render-phase reseed idiom every editor dialog in this app uses: when
 * `open` is true and `key` changes (a different row, or "new"), `seed` runs
 * once, synchronously in the same render — no effect, no flash of stale
 * values before the real ones land.
 *
 * Closing clears the remembered key, so reopening — even for another "new
 * X" with the same key shape — always re-seeds instead of keeping the last
 * one's typed-in values. That was the actual cause of an earlier bug: a
 * dialog that skipped this close-clears-key step kept whatever was last
 * typed across a cancel-then-reopen.
 *
 * Callers still own their individual `useState` fields — this hook only
 * owns the "should I reseed right now" bookkeeping, since the fields
 * themselves differ too much in shape and per-field transforms to generalize.
 */
export function useReseedOnOpen(open: boolean, key: string, seed: () => void): void {
  const [lastKey, setLastKey] = useState("");
  if (!open && lastKey !== "") setLastKey("");
  if (open && key !== lastKey) {
    setLastKey(key);
    seed();
  }
}
