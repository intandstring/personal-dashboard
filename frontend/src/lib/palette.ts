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

/**
 * Ink for text sitting ON a filled palette color (calendar chips), measured
 * per slot against both themes' values. Green reads best with white; blue is
 * the one slot whose ink must flip with the theme (see --palette-blue-ink);
 * the rest pass with near-black on both.
 */
const PALETTE_INK: Record<string, string> = {
  blue: "var(--palette-blue-ink)",
  green: "#ffffff",
  magenta: "#111111",
  yellow: "#111111",
  aqua: "#111111",
  orange: "#111111",
};

export function paletteInk(slot?: string | null): string {
  return (slot && PALETTE_INK[slot]) || "#111111";
}
