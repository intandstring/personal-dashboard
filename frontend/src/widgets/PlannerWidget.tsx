import { useMemo, useState } from "react";
import FullCalendar from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/daygrid";
import interactionPlugin from "@fullcalendar/interaction";
import type {
  DatesSetArg,
  EventClickArg,
  EventContentArg,
  EventDropArg,
} from "@fullcalendar/core";
import { usePlannerCategories, usePlannerEvents, useUpdatePlannerEvent } from "@/api/planner";
import { paletteColor, paletteInk } from "@/lib/palette";
import {
  PLANNER_DIALOG_CLOSED,
  PlannerEventDialog,
  timeRange,
  type PlannerDialogState,
} from "./PlannerEventDialog";
import { Tooltip, TooltipContent, TooltipTrigger } from "@/components/ui/tooltip";

function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

/** Shift an ISO date by whole days, staying in the yyyy-MM-dd domain. */
function shiftIso(iso: string, days: number): string {
  const [y, m, d] = iso.split("-").map(Number);
  return isoDate(new Date(y, m - 1, d + days));
}
const nextDay = (iso: string) => shiftIso(iso, 1);
const prevDay = (iso: string) => shiftIso(iso, -1);

export function PlannerWidget() {
  const [range, setRange] = useState<{ from: string; to: string } | null>(null);
  const [dialog, setDialog] = useState<PlannerDialogState>(PLANNER_DIALOG_CLOSED);

  const { data: events } = usePlannerEvents(range?.from ?? null, range?.to ?? null);
  const { data: categories } = usePlannerCategories();
  const updateEvent = useUpdatePlannerEvent();

  const catByCode = useMemo(
    () => new Map((categories ?? []).map((c) => [c.code, c])),
    [categories],
  );

  const calendarEvents = useMemo(
    () =>
      (events ?? []).map((e) => ({
        id: String(e.id),
        title: e.title,
        // A start time makes FullCalendar order the day's events; without one
        // the event is all-day and sorts first.
        start: e.startTime ? `${e.date}T${e.startTime}` : e.date,
        // FullCalendar's all-day end is exclusive, so a span through endDate
        // ends the day after. Only set it for a genuine multi-day event.
        end: !e.startTime && e.endDate && e.endDate > e.date ? nextDay(e.endDate) : undefined,
        allDay: !e.startTime,
        extendedProps: {
          color: paletteColor(catByCode.get(e.category)?.color),
          ink: paletteInk(catByCode.get(e.category)?.color),
          time: timeRange(e),
          categoryLabel: catByCode.get(e.category)?.label ?? e.category,
        },
      })),
    [events, catByCode],
  );

  const onDatesSet = (arg: DatesSetArg) => {
    setRange({
      from: isoDate(arg.start),
      to: isoDate(new Date(arg.end.getTime() - 86400000)),
    });
  };

  const onEventClick = (arg: EventClickArg) => {
    const event = (events ?? []).find((e) => String(e.id) === arg.event.id);
    if (event) setDialog({ open: true, event, date: event.date });
  };

  // Dragging a chip to another day rewrites the date; times ride along, and a
  // multi-day span moves with it (FullCalendar hands back the shifted end,
  // exclusive, so the inclusive end date is the day before).
  const onEventDrop = (arg: EventDropArg) => {
    const event = (events ?? []).find((e) => String(e.id) === arg.event.id);
    if (!event || !arg.event.start) {
      arg.revert();
      return;
    }
    const start = isoDate(arg.event.start);
    const endExclusive = arg.event.end ? isoDate(arg.event.end) : null;
    const endDate = !event.startTime && endExclusive ? prevDay(endExclusive) : null;
    updateEvent.mutate(
      {
        id: event.id,
        request: {
          title: event.title,
          category: event.category,
          date: start,
          endDate: endDate && endDate > start ? endDate : null,
          startTime: event.startTime ?? null,
          endTime: event.endTime ?? null,
          notes: event.notes ?? null,
        },
      },
      { onError: () => arg.revert() },
    );
  };

  // The chip is a solid fill of its category color (per-slot ink keeps the
  // text readable); time + title is what a month cell fits, the tooltip
  // carries the rest.
  const renderEvent = (arg: EventContentArg) => {
    const { color, ink, time, categoryLabel } = arg.event.extendedProps as {
      color: string;
      ink: string;
      time: string;
      categoryLabel: string;
    };
    return (
      <Tooltip>
        <TooltipTrigger
          render={
            <span
              className="flex w-full min-w-0 items-center gap-1 rounded-[4px] px-1 py-px text-[11px] leading-tight"
              style={{ background: color, color: ink }}
            >
              {time && <span className="shrink-0">{time.split(" ")[0]}</span>}
              <span className="truncate font-medium">{arg.event.title}</span>
            </span>
          }
        />
        <TooltipContent>
          {arg.event.title}
          {time ? ` · ${time}` : ""} · {categoryLabel}
        </TooltipContent>
      </Tooltip>
    );
  };

  return (
    <div className="flex h-full flex-col text-sm">
      <div className="min-h-0 flex-1">
        <FullCalendar
          plugins={[dayGridPlugin, interactionPlugin]}
          initialView="dayGridMonth"
          height="100%"
          customButtons={{
            newEvent: {
              text: "+ New event",
              click: () => setDialog({ open: true, event: null, date: isoDate(new Date()) }),
            },
          }}
          headerToolbar={{ left: "prev,next today", center: "title", right: "newEvent" }}
          events={calendarEvents}
          dayMaxEvents={true}
          moreLinkClick="popover"
          displayEventTime={false}
          // The category dot carries the color; neutralize FullCalendar's
          // default blue block styling so all-day and timed chips match.
          eventBackgroundColor="transparent"
          eventBorderColor="transparent"
          eventTextColor="inherit"
          editable={true}
          eventStartEditable={true}
          eventDurationEditable={false}
          eventContent={renderEvent}
          datesSet={onDatesSet}
          eventClick={onEventClick}
          eventDrop={onEventDrop}
        />
      </div>
      <PlannerEventDialog dialog={dialog} onClose={() => setDialog(PLANNER_DIALOG_CLOSED)} />
    </div>
  );
}
