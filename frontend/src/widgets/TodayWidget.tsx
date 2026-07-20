import { useEffect, useMemo, useState } from "react";
import { Plus } from "lucide-react";
import { usePlannerCategories, usePlannerEvents } from "@/api/planner";
import type { PlannerEvent } from "@/api/types/planner";
import { paletteColor } from "@/lib/palette";
import {
  PLANNER_DIALOG_CLOSED,
  PlannerEventDialog,
  timeRange,
  type PlannerDialogState,
} from "./PlannerEventDialog";
import { Button } from "@/components/ui/button";

function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

/** "HH:mm" now, re-evaluated every minute so the divider tracks the clock. */
function useNowHHMM(): string {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const t = setInterval(() => setNow(new Date()), 60_000);
    return () => clearInterval(t);
  }, []);
  return `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`;
}

/** An event is "past" once it has fully ended (or its start passed, if no end). */
function isPast(event: PlannerEvent, nowHHMM: string): boolean {
  if (!event.startTime) return false;
  const reference = event.endTime ?? event.startTime;
  return reference.slice(0, 5) <= nowHHMM;
}

export function TodayWidget() {
  const today = isoDate(new Date());
  const { data: events } = usePlannerEvents(today, today);
  const { data: categories } = usePlannerCategories();
  const [dialog, setDialog] = useState<PlannerDialogState>(PLANNER_DIALOG_CLOSED);
  const nowHHMM = useNowHHMM();

  const catByCode = useMemo(
    () => new Map((categories ?? []).map((c) => [c.code, c])),
    [categories],
  );

  // All-day events stay pinned on top; only timed events sort around "now".
  const allDay = (events ?? []).filter((e) => !e.startTime);
  const timed = (events ?? []).filter((e) => e.startTime);
  const past = timed.filter((e) => isPast(e, nowHHMM));
  const upcoming = timed.filter((e) => !isPast(e, nowHHMM));

  const heading = new Date().toLocaleDateString(undefined, {
    weekday: "long",
    month: "short",
    day: "numeric",
  });

  const row = (event: PlannerEvent, dimmed: boolean) => {
    const category = catByCode.get(event.category);
    const time = timeRange(event);
    return (
      <button
        key={event.id}
        type="button"
        onClick={() => setDialog({ open: true, event, date: event.date })}
        className={`flex w-full items-center gap-2 rounded-md px-1.5 py-1.5 text-left text-sm hover:bg-accent ${
          dimmed ? "opacity-50" : ""
        }`}
      >
        <span
          className="h-4 w-1 shrink-0 rounded-full"
          style={{ background: paletteColor(category?.color) }}
          title={category?.label}
          aria-hidden
        />
        <span className="w-24 shrink-0 text-xs text-muted-foreground">
          {time || "all day"}
        </span>
        <span className="min-w-0 truncate">{event.title}</span>
      </button>
    );
  };

  return (
    <div className="flex h-full flex-col gap-1">
      <div className="flex items-center gap-2">
        <span className="text-sm font-medium">{heading}</span>
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="Add event"
          className="ml-auto"
          onClick={() => setDialog({ open: true, event: null, date: today })}
        >
          <Plus className="size-4" />
        </Button>
      </div>
      <div className="min-h-0 flex-1 overflow-auto">
        {allDay.map((e) => row(e, false))}
        {past.map((e) => row(e, true))}
        {past.length > 0 && upcoming.length > 0 && (
          <div className="flex items-center gap-1.5 px-1.5 py-1" aria-label={`Now, ${nowHHMM}`}>
            <span className="text-[10px] font-medium text-primary">{nowHHMM}</span>
            <span className="h-px flex-1 bg-primary/40" />
          </div>
        )}
        {upcoming.map((e) => row(e, false))}
        {events?.length === 0 && (
          <p className="py-6 text-center text-sm text-muted-foreground">
            Nothing planned today.
          </p>
        )}
      </div>
      <PlannerEventDialog dialog={dialog} onClose={() => setDialog(PLANNER_DIALOG_CLOSED)} />
    </div>
  );
}
