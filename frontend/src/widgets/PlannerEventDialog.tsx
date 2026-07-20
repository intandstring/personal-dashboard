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
  const [start, setStart] = useState("");
  const [end, setEnd] = useState("");
  const [notes, setNotes] = useState("");
  const [lastKey, setLastKey] = useState("");

  // Re-seed form state each time the dialog opens for a different target.
  // Categories arrive asynchronously, so key on the default too.
  const key = `${dialog.open}-${editing?.id ?? "new"}-${dialog.date}-${defaultCategory}`;
  if (dialog.open && key !== lastKey) {
    setLastKey(key);
    setTitle(editing?.title ?? "");
    setCategory(editing?.category ?? defaultCategory);
    setDate(editing?.date ?? dialog.date);
    setStart(hhmm(editing?.startTime));
    setEnd(hhmm(editing?.endTime));
    setNotes(editing?.notes ?? "");
  }

  const endWithoutStart = end !== "" && start === "";
  const endNotAfterStart = start !== "" && end !== "" && end <= start;

  const save = () => {
    const request: PlannerEventRequest = {
      title: title.trim(),
      category,
      date,
      startTime: start || null,
      endTime: end || null,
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
          <div className="grid gap-2">
            <Label htmlFor="event-date">Date</Label>
            <Input
              id="event-date"
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="event-start">
                Start<span className="font-normal text-muted-foreground"> — optional</span>
              </Label>
              <Input
                id="event-start"
                type="time"
                value={start}
                onChange={(e) => setStart(e.target.value)}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="event-end">
                End<span className="font-normal text-muted-foreground"> — optional</span>
              </Label>
              <Input
                id="event-end"
                type="time"
                value={end}
                onChange={(e) => setEnd(e.target.value)}
              />
            </div>
          </div>
          {(endWithoutStart || endNotAfterStart) && (
            <p className="text-xs text-destructive">
              {endWithoutStart
                ? "An end time needs a start time."
                : "End time must be after the start time."}
            </p>
          )}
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
              !title.trim() || !date || !category || endWithoutStart || endNotAfterStart
            }
          >
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
