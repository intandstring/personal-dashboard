/**
 * Recharts styles its tooltip with hardcoded light-mode inline styles — a white
 * card with grey text — which is unreadable on a dark dashboard. Spreading this
 * onto a <Tooltip> hands it the theme's own variables instead, so it follows
 * whichever mode is active.
 */
export const tooltipTheme = {
  contentStyle: {
    background: "var(--popover)",
    color: "var(--popover-foreground)",
    border: "1px solid var(--border)",
    borderRadius: "var(--radius-md)",
    fontSize: 12,
    padding: "6px 10px",
    boxShadow: "0 4px 12px rgb(0 0 0 / 0.15)",
  },
  labelStyle: { color: "var(--muted-foreground)", marginBottom: 2 },
  itemStyle: { color: "var(--popover-foreground)" },
  cursor: { stroke: "var(--border)", strokeWidth: 1 },
} as const;
