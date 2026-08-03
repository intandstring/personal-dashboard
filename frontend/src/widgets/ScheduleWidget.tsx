import { useEffect, useMemo, useState } from "react";
import { Plus } from "lucide-react";
import { useAllPlannerEvents, usePlannerCategories } from "@/api/planner";
import type { PlannerEvent } from "@/api/types/planner";
import { paletteColor, paletteInk } from "@/lib/palette";
import { isoDate } from "@/lib/date";
import {
  PLANNER_DIALOG_CLOSED,
  PlannerEventDialog,
  timeRange,
  type PlannerDialogState,
} from "./PlannerEventDialog";
import { Button } from "@/components/ui/button";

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

/** yyyy-MM-dd → a local Date; `new Date(iso)` would parse it as UTC. */
function fromIso(iso: string): Date {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(y, m - 1, d);
}

/**
 * A day header that stays readable at a glance: the next two days get names,
 * everything else gets a date, and the year appears only when it isn't the
 * current one.
 */
function dayLabel(iso: string, todayIso: string): string {
  if (iso === todayIso) return "Today";
  const date = fromIso(iso);
  const today = fromIso(todayIso);
  const days = Math.round((date.getTime() - today.getTime()) / 86_400_000);
  if (days === 1) return "Tomorrow";
  return date.toLocaleDateString(undefined, {
    weekday: "short",
    month: "short",
    day: "numeric",
    year: date.getFullYear() === today.getFullYear() ? undefined : "numeric",
  });
}

/** "Aug 12" — the through-date on a multi-day all-day event. */
function shortDate(iso: string): string {
  return fromIso(iso).toLocaleDateString(undefined, { month: "short", day: "numeric" });
}

export function ScheduleWidget() {
  const today = isoDate(new Date());
  const { data: events } = useAllPlannerEvents();
  const { data: categories } = usePlannerCategories();
  const [dialog, setDialog] = useState<PlannerDialogState>(PLANNER_DIALOG_CLOSED);
  const [activeCategories, setActiveCategories] = useState<Set<string>>(new Set());
  const nowHHMM = useNowHHMM();

  const catByCode = useMemo(
    () => new Map((categories ?? []).map((c) => [c.code, c])),
    [categories],
  );

  const toggleCategory = (code: string) =>
    setActiveCategories((prev) => {
      const next = new Set(prev);
      if (!next.delete(code)) next.add(code);
      return next;
    });

  // Today onwards only. A multi-day event that began earlier but is still
  // running counts as current, so the test is its last day, not its first.
  // An event has exactly one category, so selecting several widens the view
  // (union) rather than narrowing it the way the links tag filter does.
  const visible = (events ?? []).filter(
    (e) =>
      (e.endDate ?? e.date) >= today &&
      (activeCategories.size === 0 || activeCategories.has(e.category)),
  );

  // The server already returns agenda order (day, all-day first, then by time),
  // so grouping is a single pass and the day keys come out sorted. An event
  // already under way is filed under today rather than its start date, which
  // has scrolled off the top of the list.
  const days = useMemo(() => {
    const byDate = new Map<string, PlannerEvent[]>();
    for (const event of visible) {
      const key = event.date < today ? today : event.date;
      const bucket = byDate.get(key);
      if (bucket) bucket.push(event);
      else byDate.set(key, [event]);
    }
    return [...byDate.entries()];
  }, [visible, today]);

  const row = (event: PlannerEvent, dimmed: boolean) => {
    const category = catByCode.get(event.category);
    const time = timeRange(event);
    const through = event.endDate && event.endDate > event.date ? event.endDate : null;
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
        {through && (
          <span className="ml-auto shrink-0 pl-2 text-xs text-muted-foreground">
            → {shortDate(through)}
          </span>
        )}
      </button>
    );
  };

  // Today keeps the "now" divider from the old Today widget: all-day items
  // first, then what has already happened, dimmed, above the line.
  const todayRows = (dayEvents: PlannerEvent[]) => {
    const allDay = dayEvents.filter((e) => !e.startTime);
    const timed = dayEvents.filter((e) => e.startTime);
    const past = timed.filter((e) => isPast(e, nowHHMM));
    const upcoming = timed.filter((e) => !isPast(e, nowHHMM));
    return (
      <>
        {allDay.map((e) => row(e, false))}
        {past.map((e) => row(e, true))}
        {past.length > 0 && upcoming.length > 0 && (
          <div className="flex items-center gap-1.5 px-1.5 py-1" aria-label={`Now, ${nowHHMM}`}>
            <span className="text-[10px] font-medium text-primary">{nowHHMM}</span>
            <span className="h-px flex-1 bg-primary/40" />
          </div>
        )}
        {upcoming.map((e) => row(e, false))}
      </>
    );
  };

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-start gap-2">
        {/* Categories are a fixed lookup, not user-generated tags, so every one
            is offered — chips that came and went with the data would jitter. */}
        <div className="flex flex-wrap items-center gap-1">
          <button
            type="button"
            onClick={() => setActiveCategories(new Set())}
            className={`rounded-full border px-2 py-0.5 text-xs ${
              activeCategories.size === 0 ? "bg-secondary font-medium" : "text-muted-foreground"
            }`}
          >
            All
          </button>
          {(categories ?? []).map((category) => {
            const on = activeCategories.has(category.code);
            return (
              <button
                key={category.code}
                type="button"
                aria-pressed={on}
                onClick={() => toggleCategory(category.code)}
                className="rounded-full border px-2 py-0.5 text-xs font-medium"
                style={
                  on
                    ? {
                        background: paletteColor(category.color),
                        color: paletteInk(category.color),
                        borderColor: "transparent",
                      }
                    : undefined
                }
              >
                {category.label}
              </button>
            );
          })}
        </div>
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="Add event"
          className="ml-auto shrink-0"
          onClick={() => setDialog({ open: true, event: null, date: today })}
        >
          <Plus className="size-4" />
        </Button>
      </div>

      <div className="min-h-0 flex-1 overflow-auto">
        {days.map(([date, dayEvents]) => (
          <div key={date}>
            <div className="sticky top-0 z-10 bg-card px-1.5 py-1 text-xs font-medium text-muted-foreground">
              {dayLabel(date, today)}
            </div>
            {date === today ? todayRows(dayEvents) : dayEvents.map((e) => row(e, false))}
          </div>
        ))}
        {days.length === 0 && (
          <p className="py-6 text-center text-sm text-muted-foreground">
            {activeCategories.size > 0
              ? "Nothing coming up in these categories."
              : "Nothing coming up."}
          </p>
        )}
      </div>

      <PlannerEventDialog dialog={dialog} onClose={() => setDialog(PLANNER_DIALOG_CLOSED)} />
    </div>
  );
}
