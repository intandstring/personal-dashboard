import { useState } from "react";
import {
  useCreatePlannerEvent,
  useDeletePlannerEvent,
  usePlannerCategories,
  useUpdatePlannerEvent,
} from "@/api/planner";
import type { PlannerEvent, PlannerEventRequest } from "@/api/types/planner";
import { paletteColor } from "@/lib/palette";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";

export interface PlannerDialogState {
  open: boolean;
  event: PlannerEvent | null;
  /** Prefilled date for a new event (the clicked day, or today). */
  date: string;
}

export const PLANNER_DIALOG_CLOSED: PlannerDialogState = { open: false, event: null, date: "" };

/** Backend LocalTime is "HH:mm:ss"; inputs and display want "HH:mm". */
export function hhmm(time?: string | null): string {
  return time ? time.slice(0, 5) : "";
}

/**
 * Times are plain text inputs in 24-hour form, not `type="time"`: the native
 * picker follows the OS clock format, and its AM/PM produced events like
 * "14:30 → 01:30" that were valid to the machine and nonsense to the user.
 */
const TIME_RE = /^([01]\d|2[0-3]):[0-5]\d$/;

/** "930" → "09:30", "1430" → "14:30"; anything else is returned as typed. */
function normalizeTime(raw: string): string {
  const digits = raw.replace(/[^\d]/g, "");
  if (/^\d{3,4}$/.test(digits)) {
    const padded = digits.padStart(4, "0");
    return `${padded.slice(0, 2)}:${padded.slice(2)}`;
  }
  return raw.trim();
}

/** "9:00 – 10:30", "9:00", or "" for all-day. */
export function timeRange(event: PlannerEvent): string {
  if (!event.startTime) return "";
  const start = hhmm(event.startTime);
  return event.endTime ? `${start} – ${hhmm(event.endTime)}` : start;
}

export function PlannerEventDialog({
  dialog,
  onClose,
}: {
  dialog: PlannerDialogState;
  onClose: () => void;
}) {
  const createEvent = useCreatePlannerEvent();
  const updateEvent = useUpdatePlannerEvent();
  const deleteEvent = useDeletePlannerEvent();

  const { data: categories } = usePlannerCategories();
  const defaultCategory = (categories ?? []).find((c) => c.isDefault)?.code ?? "";

  const editing = dialog.event;
  const [title, setTitle] = useState("");
  const [category, setCategory] = useState("");
  const [date, setDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [allDay, setAllDay] = useState(true);
  const [start, setStart] = useState("");
  const [end, setEnd] = useState("");
  const [notes, setNotes] = useState("");
  const [lastKey, setLastKey] = useState("");

  // Re-seed form state each time the dialog opens for a different target.
  // Categories arrive asynchronously, so key on the default too.
  // Closing clears the seed key, so reopening — even to add another event —
  // always re-seeds instead of keeping the last one's typed-in values.
  if (!dialog.open && lastKey !== "") setLastKey("");
  const key = `${dialog.open}-${editing?.id ?? "new"}-${dialog.date}-${defaultCategory}`;
  if (dialog.open && key !== lastKey) {
    setLastKey(key);
    setTitle(editing?.title ?? "");
    setCategory(editing?.category ?? defaultCategory);
    setDate(editing?.date ?? dialog.date);
    setEndDate(editing?.endDate ?? "");
    // No start time is what "all day" means in storage; new events default to it.
    setAllDay(editing ? !editing.startTime : true);
    setStart(hhmm(editing?.startTime));
    setEnd(hhmm(editing?.endTime));
    setNotes(editing?.notes ?? "");
  }

  const toggleAllDay = (checked: boolean) => {
    setAllDay(checked);
    if (checked) {
      setStart("");
      setEnd("");
    } else {
      // A timed event can't span days, so switching to timed drops the end date.
      setEndDate("");
    }
  };

  // A multi-day span only exists for an all-day event and can't run backwards.
  const spanInvalid = allDay && endDate !== "" && endDate < date;

  // Time rules only apply to a timed event; all-day skips them entirely.
  const startInvalid = !allDay && start !== "" && !TIME_RE.test(start);
  const endInvalid = !allDay && end !== "" && !TIME_RE.test(end);
  const bothValid = !startInvalid && !endInvalid;
  // "HH:mm" strings compare correctly as text once both are valid.
  const endNotAfterStart = !allDay && bothValid && start !== "" && end !== "" && end <= start;
  const timeProblem = allDay
    ? null
    : startInvalid || endInvalid
      ? "Times are 24-hour, like 14:30."
      : endNotAfterStart
        ? "End time must be after the start time."
        : null;
  // A timed event must have a start; the empty field disables Save without nagging.
  const startMissing = !allDay && start === "";

  const save = () => {
    const request: PlannerEventRequest = {
      title: title.trim(),
      category,
      date,
      // A span only for an all-day event, and only when it actually reaches
      // past the first day — otherwise it's just a single-day event.
      endDate: allDay && endDate && endDate > date ? endDate : null,
      startTime: allDay ? null : start || null,
      endTime: allDay ? null : end || null,
      notes: notes.trim() || null,
    };
    const action = editing
      ? updateEvent.mutateAsync({ id: editing.id, request })
      : createEvent.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing) deleteEvent.mutateAsync(editing.id).then(onClose);
  };

  return (
    <Dialog open={dialog.open} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit event" : "New event"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="event-title">Title</Label>
            <Input
              id="event-title"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. Dentist"
              maxLength={120}
              autoFocus
            />
          </div>
          <div className="grid gap-2">
            <Label>Category</Label>
            <div className="flex flex-wrap gap-1.5">
              {(categories ?? []).map((c) => (
                <Button
                  key={c.code}
                  type="button"
                  variant={category === c.code ? "default" : "outline"}
                  size="sm"
                  aria-pressed={category === c.code}
                  onClick={() => setCategory(c.code)}
                >
                  <span
                    className="size-2.5 rounded-full"
                    style={{ background: paletteColor(c.color) }}
                    aria-hidden
                  />
                  {c.label}
                </Button>
              ))}
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="event-date">{allDay ? "Start date" : "Date"}</Label>
              <Input
                id="event-date"
                type="date"
                value={date}
                onChange={(e) => setDate(e.target.value)}
              />
            </div>
            {/* Multi-day spans are all-day only; a timed event has no end date. */}
            {allDay && (
              <div className="grid gap-2">
                <Label htmlFor="event-end-date">
                  End date<span className="font-normal text-muted-foreground"> — optional</span>
                </Label>
                <Input
                  id="event-end-date"
                  type="date"
                  value={endDate}
                  min={date || undefined}
                  aria-invalid={spanInvalid || undefined}
                  onChange={(e) => setEndDate(e.target.value)}
                />
              </div>
            )}
          </div>
          {spanInvalid && (
            <p className="text-xs text-destructive">The end date can't be before the start date.</p>
          )}
          <label className="flex items-center gap-2 text-sm">
            <input
              type="checkbox"
              checked={allDay}
              onChange={(e) => toggleAllDay(e.target.checked)}
              className="size-4 accent-primary"
            />
            All day
          </label>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="event-start" className={allDay ? "text-muted-foreground" : ""}>
                Start<span className="font-normal text-muted-foreground"> — 24h</span>
              </Label>
              <Input
                id="event-start"
                inputMode="numeric"
                placeholder="14:30"
                maxLength={5}
                value={start}
                disabled={allDay}
                aria-invalid={startInvalid || undefined}
                onChange={(e) => setStart(e.target.value)}
                onBlur={() => setStart(normalizeTime(start))}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="event-end" className={allDay ? "text-muted-foreground" : ""}>
                End<span className="font-normal text-muted-foreground"> — optional</span>
              </Label>
              <Input
                id="event-end"
                inputMode="numeric"
                placeholder="16:00"
                maxLength={5}
                value={end}
                disabled={allDay}
                aria-invalid={endInvalid || undefined}
                onChange={(e) => setEnd(e.target.value)}
                onBlur={() => setEnd(normalizeTime(end))}
              />
            </div>
          </div>
          {timeProblem && <p className="text-xs text-destructive">{timeProblem}</p>}
          <div className="grid gap-2">
            <Label htmlFor="event-notes">Notes</Label>
            <Textarea
              id="event-notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Optional"
              maxLength={500}
            />
          </div>
        </div>
        <DialogFooter>
          {editing && (
            <Button variant="destructive" onClick={remove}>
              Delete
            </Button>
          )}
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button
            onClick={save}
            disabled={
              !title.trim() ||
              !date ||
              !category ||
              timeProblem !== null ||
              startMissing ||
              spanInvalid
            }
          >
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
