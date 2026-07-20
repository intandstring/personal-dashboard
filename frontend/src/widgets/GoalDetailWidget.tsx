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
import { useGoalProgress, useGoals } from "@/api/goals";
import { tooltipTheme } from "./chartTheme";

export function GoalDetailWidget() {
  const { data: goals } = useGoals();
  const [selectedId, setSelectedId] = useState<number | null>(null);

  const goalId = selectedId ?? goals?.[0]?.id ?? null;
  const goal = (goals ?? []).find((g) => g.id === goalId) ?? null;
  const { data: progress } = useGoalProgress(goalId);

  const chartData = useMemo(
    () =>
      (progress ?? []).map((p) => ({
        date: new Date(p.loggedAt).toLocaleDateString(undefined, {
          month: "short",
          day: "numeric",
        }),
        value: p.value,
      })),
    [progress],
  );

  if (!goals || goals.length === 0) {
    return (
      <p className="text-sm text-muted-foreground">
        Create a goal first — its progress history will chart here.
      </p>
    );
  }

  return (
    <div className="flex h-full flex-col gap-2">
      <select
        aria-label="Goal"
        className="h-8 self-start rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
        value={goalId ?? ""}
        onChange={(e) => setSelectedId(Number(e.target.value))}
      >
        {goals.map((g) => (
          <option key={g.id} value={g.id}>
            {g.title}
          </option>
        ))}
      </select>
      <div className="min-h-0 flex-1">
        {chartData.length === 0 ? (
          <p className="text-sm text-muted-foreground">No progress logged yet.</p>
        ) : (
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartData} margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
              <CartesianGrid strokeDasharray="3 3" className="stroke-border" />
              <XAxis dataKey="date" fontSize={11} tickLine={false} />
              <YAxis
                fontSize={11}
                tickLine={false}
                width={40}
                domain={[0, goal ? Math.max(goal.targetValue, ...chartData.map((d) => d.value)) : "auto"]}
              />
              <Tooltip
                {...tooltipTheme}
                formatter={(value) => [
                  `${value}${goal?.unit ? ` ${goal.unit}` : ""}`,
                  "value",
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
