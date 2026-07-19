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

const RANGE_DAYS = 56; // last 8 weeks

function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function FitnessTrendWidget() {
  const [from, to] = useMemo(() => {
    const end = new Date();
    const start = new Date();
    start.setDate(start.getDate() - RANGE_DAYS);
    return [isoDate(start), isoDate(end)];
  }, []);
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

  const chartData = useMemo(
    () =>
      ofType
        .filter((w) => (useAmount ? w.amount != null : true))
        .map((w) => ({
          date: new Date(`${w.date}T00:00:00`).toLocaleDateString(undefined, {
            month: "short",
            day: "numeric",
          }),
          value: useAmount ? w.amount : w.durationMinutes,
        })),
    [ofType, useAmount],
  );

  const Icon = lookupIcon(typeValue?.icon);

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-center gap-2">
        <Icon className="size-4 text-muted-foreground" />
        <select
          aria-label="Exercise type"
          className="h-8 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
          value={type}
          onChange={(e) => setSelected(e.target.value)}
        >
          {(types ?? []).map((t) => (
            <option key={t.code} value={t.code}>
              {t.label}
            </option>
          ))}
        </select>
        <span className="text-xs text-muted-foreground">
          {metricLabel} · last 8 weeks
        </span>
      </div>
      <div className="min-h-0 flex-1">
        {chartData.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            No {typeValue?.label ?? type} workouts {useAmount ? "with an amount " : ""}in the
            last 8 weeks —
            log some from the calendar.
          </p>
        ) : (
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartData} margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
              <CartesianGrid strokeDasharray="3 3" className="stroke-border" />
              <XAxis dataKey="date" fontSize={11} tickLine={false} />
              <YAxis fontSize={11} tickLine={false} width={45} />
              <Tooltip formatter={(value) => [`${Number(value).toLocaleString()} ${metricLabel}`, typeValue?.label ?? type]} />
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
