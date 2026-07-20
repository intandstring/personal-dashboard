/**
 * The dashboard's categorical palette: named slots resolved to
 * theme-appropriate colors by the `--palette-*` CSS variables in index.css
 * (validated for color-vision safety and contrast on both themes).
 *
 * Lookup tables (budget_category, planner_category) own a slot name per row —
 * color follows the entity, never its rank.
 */
export const PALETTE: Record<string, string> = {
  blue: "var(--palette-blue)",
  green: "var(--palette-green)",
  magenta: "var(--palette-magenta)",
  yellow: "var(--palette-yellow)",
  aqua: "var(--palette-aqua)",
  orange: "var(--palette-orange)",
};

export const NEUTRAL = "var(--palette-gray)";

/** Resolve a slot name from a lookup row; unknown or missing slots go gray. */
export function paletteColor(slot?: string | null): string {
  return (slot && PALETTE[slot]) || NEUTRAL;
}
