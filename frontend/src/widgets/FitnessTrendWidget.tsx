import { useMemo, useState } from "react";
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { useWorkouts, useWorkoutTypes } from "@/api/fitness";
import { defaultCode } from "@/api/types/lookup";
import { lookupIcon } from "./lookupIcons";
import { tooltipTheme } from "./chartTheme";

// `label` names the option; `phrase` is how it reads mid-sentence, where
// "the last 1 year" would grate.
const RANGES = [
  { days: 28, label: "4 weeks", phrase: "4 weeks" },
  { days: 56, label: "8 weeks", phrase: "8 weeks" },
  { days: 182, label: "6 months", phrase: "6 months" },
  { days: 365, label: "1 year", phrase: "year" },
] as const;

const DEFAULT_RANGE = 56;

const selectClass =
  "h-8 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50";

function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function FitnessTrendWidget() {
  const [rangeDays, setRangeDays] = useState<number>(DEFAULT_RANGE);
  const rangePhrase =
    RANGES.find((r) => r.days === rangeDays)?.phrase ?? `${rangeDays} days`;

  const [from, to] = useMemo(() => {
    const end = new Date();
    const start = new Date();
    start.setDate(start.getDate() - rangeDays);
    return [isoDate(start), isoDate(end)];
  }, [rangeDays]);
  const { data: workouts } = useWorkouts(from, to);
  const { data: types } = useWorkoutTypes();

  const [selected, setSelected] = useState<string | null>(null);

  // Default to the type with the most logged workouts in range.
  const type = useMemo(() => {
    if (selected) return selected;
    const counts = new Map<string, number>();
    for (const w of workouts ?? []) counts.set(w.type, (counts.get(w.type) ?? 0) + 1);
    let best = defaultCode(types);
    let bestCount = 0;
    for (const [t, c] of counts) {
      if (c > bestCount) [best, bestCount] = [t, c];
    }
    return best;
  }, [selected, workouts, types]);

  const typeValue = (types ?? []).find((t) => t.code === type);
  const unit = typeValue?.amountUnit;
  const ofType = useMemo(
    () => (workouts ?? []).filter((w) => w.type === type),
    [workouts, type],
  );

  // Plot the type's amount (steps, km, ...) when any workout has one; fall
  // back to minutes so types without amounts still chart.
  const useAmount = unit != null && ofType.some((w) => w.amount != null);
  const metricLabel = useAmount ? unit : "minutes";

  // A range of a year spans two of them, so "Jul 19" alone would be ambiguous.
  const showYear = rangeDays > 182;

  const chartData = useMemo(
    () =>
      ofType
        .filter((w) => (useAmount ? w.amount != null : true))
        .map((w) => ({
          date: new Date(`${w.date}T00:00:00`).toLocaleDateString(undefined, {
            month: "short",
            day: "numeric",
            ...(showYear ? { year: "2-digit" as const } : {}),
          }),
          value: useAmount ? w.amount : w.durationMinutes,
        })),
    [ofType, useAmount, showYear],
  );

  const Icon = lookupIcon(typeValue?.icon);

  return (
    <div className="flex h-full flex-col gap-2">
      {/* Wraps rather than overflows: two selects plus the unit do not always
          fit a narrow widget on one line. */}
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
        <Icon className="size-4 shrink-0 text-muted-foreground" />
        <select
          aria-label="Exercise type"
          className={selectClass}
          value={type}
          onChange={(e) => setSelected(e.target.value)}
        >
          {(types ?? []).map((t) => (
            <option key={t.code} value={t.code}>
              {t.label}
            </option>
          ))}
        </select>
        <select
          aria-label="Timeframe"
          className={selectClass}
          value={rangeDays}
          onChange={(e) => setRangeDays(Number(e.target.value))}
        >
          {RANGES.map((r) => (
            <option key={r.days} value={r.days}>
              {r.label}
            </option>
          ))}
        </select>
      </div>
      <div className="min-h-0 flex-1">
        {chartData.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            No {typeValue?.label ?? type} workouts {useAmount ? "with an amount " : ""}in the
            last {rangePhrase} — log some from the calendar, or widen the timeframe.
          </p>
        ) : (
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartData} margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
              <CartesianGrid strokeDasharray="3 3" className="stroke-border" />
              {/* A year of sessions is far more points than there are pixels
                  for labels, so ticks thin out and the ends always show. */}
              <XAxis
                dataKey="date"
                fontSize={11}
                tickLine={false}
                interval="preserveStartEnd"
                minTickGap={24}
              />
              <YAxis fontSize={11} tickLine={false} width={45} />
              <Tooltip
                {...tooltipTheme}
                formatter={(value) => [
                  `${Number(value).toLocaleString()} ${metricLabel}`,
                  typeValue?.label ?? type,
                ]}
              />
              <Line
                type="monotone"
                dataKey="value"
                stroke="var(--primary)"
                strokeWidth={2}
                dot={{ r: 3 }}
              />
            </LineChart>
          </ResponsiveContainer>
        )}
      </div>
    </div>
  );
}
