import { useMemo, useState } from "react";
import FullCalendar from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/daygrid";
import interactionPlugin from "@fullcalendar/interaction";
import type { DateClickArg } from "@fullcalendar/interaction";
import type { DatesSetArg, EventClickArg } from "@fullcalendar/core";
import { Flame } from "lucide-react";
import {
  useCreateWorkout,
  useDeleteWorkout,
  useUpdateWorkout,
  useWorkouts,
} from "@/api/fitness";
import type { Workout, WorkoutRequest } from "@/api/types/fitness";
import { WORKOUT_TYPES } from "@/api/types/fitness";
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

function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

/** Monday-based start of week. */
function startOfWeek(d: Date): Date {
  const result = new Date(d);
  const day = (result.getDay() + 6) % 7;
  result.setDate(result.getDate() - day);
  result.setHours(0, 0, 0, 0);
  return result;
}

function weekStreak(workouts: Workout[]): number {
  const weeksWithWorkout = new Set(
    workouts.map((w) => isoDate(startOfWeek(new Date(`${w.date}T00:00:00`)))),
  );
  let streak = 0;
  const cursor = startOfWeek(new Date());
  // The current (incomplete) week doesn't break the streak if it's empty.
  if (!weeksWithWorkout.has(isoDate(cursor))) {
    cursor.setDate(cursor.getDate() - 7);
  }
  while (weeksWithWorkout.has(isoDate(cursor))) {
    streak += 1;
    cursor.setDate(cursor.getDate() - 7);
  }
  return streak;
}

interface DialogState {
  open: boolean;
  workout: Workout | null;
  date: string;
}

const CLOSED: DialogState = { open: false, workout: null, date: "" };

export function FitnessCalendarWidget() {
  const [range, setRange] = useState<{ from: string; to: string } | null>(null);
  const [dialog, setDialog] = useState<DialogState>(CLOSED);

  const { data: workouts } = useWorkouts(range?.from ?? null, range?.to ?? null);

  // Wider window for the stats strip (streak needs history beyond the visible month).
  const statsFrom = useMemo(() => {
    const d = startOfWeek(new Date());
    d.setDate(d.getDate() - 7 * 26);
    return isoDate(d);
  }, []);
  const today = isoDate(new Date());
  const { data: statsWorkouts } = useWorkouts(statsFrom, today);

  const streak = useMemo(() => weekStreak(statsWorkouts ?? []), [statsWorkouts]);
  const sessionsThisMonth = useMemo(() => {
    const prefix = today.slice(0, 7);
    return (statsWorkouts ?? []).filter((w) => w.date.startsWith(prefix)).length;
  }, [statsWorkouts, today]);

  const events = useMemo(
    () =>
      (workouts ?? []).map((w) => ({
        id: String(w.id),
        title: `${w.type} · ${w.durationMinutes}m`,
        start: w.date,
        allDay: true,
      })),
    [workouts],
  );

  const onDatesSet = (arg: DatesSetArg) => {
    setRange({
      from: isoDate(arg.start),
      to: isoDate(new Date(arg.end.getTime() - 86400000)),
    });
  };

  const onDateClick = (arg: DateClickArg) => {
    setDialog({ open: true, workout: null, date: arg.dateStr });
  };

  const onEventClick = (arg: EventClickArg) => {
    const workout = (workouts ?? []).find((w) => String(w.id) === arg.event.id);
    if (workout) setDialog({ open: true, workout, date: workout.date });
  };

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-center gap-3 text-sm text-muted-foreground">
        <span className="inline-flex items-center gap-1">
          <Flame className="size-4 text-orange-500" />
          {streak}-week streak
        </span>
        <span>·</span>
        <span>{sessionsThisMonth} sessions this month</span>
      </div>
      <div className="min-h-0 flex-1 text-sm">
        <FullCalendar
          plugins={[dayGridPlugin, interactionPlugin]}
          initialView="dayGridMonth"
          height="100%"
          headerToolbar={{ left: "prev,next today", center: "title", right: "" }}
          events={events}
          datesSet={onDatesSet}
          dateClick={onDateClick}
          eventClick={onEventClick}
        />
      </div>
      <WorkoutDialog dialog={dialog} onClose={() => setDialog(CLOSED)} />
    </div>
  );
}

function WorkoutDialog({ dialog, onClose }: { dialog: DialogState; onClose: () => void }) {
  const createWorkout = useCreateWorkout();
  const updateWorkout = useUpdateWorkout();
  const deleteWorkout = useDeleteWorkout();

  const editing = dialog.workout;
  const [date, setDate] = useState("");
  const [type, setType] = useState<string>(WORKOUT_TYPES[0]);
  const [duration, setDuration] = useState("30");
  const [notes, setNotes] = useState("");
  const [lastKey, setLastKey] = useState("");

  // Re-seed form state each time the dialog opens for a different target.
  const key = `${dialog.open}-${editing?.id ?? "new"}-${dialog.date}`;
  if (dialog.open && key !== lastKey) {
    setLastKey(key);
    setDate(editing?.date ?? dialog.date);
    setType(editing?.type ?? WORKOUT_TYPES[0]);
    setDuration(String(editing?.durationMinutes ?? 30));
    setNotes(editing?.notes ?? "");
  }

  const save = () => {
    const request: WorkoutRequest = {
      date,
      type,
      durationMinutes: Number(duration) || 0,
      notes: notes || null,
    };
    const action = editing
      ? updateWorkout.mutateAsync({ id: editing.id, request })
      : createWorkout.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing) deleteWorkout.mutateAsync(editing.id).then(onClose);
  };

  return (
    <Dialog open={dialog.open} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit workout" : "Log workout"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="workout-date">Date</Label>
            <Input
              id="workout-date"
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="workout-type">Type</Label>
            <select
              id="workout-type"
              className="h-8 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50"
              value={type}
              onChange={(e) => setType(e.target.value)}
            >
              {WORKOUT_TYPES.map((t) => (
                <option key={t} value={t}>
                  {t}
                </option>
              ))}
            </select>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="workout-duration">Duration (minutes)</Label>
            <Input
              id="workout-duration"
              type="number"
              min={1}
              value={duration}
              onChange={(e) => setDuration(e.target.value)}
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="workout-notes">Notes</Label>
            <Textarea
              id="workout-notes"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Optional"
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
          <Button onClick={save} disabled={!date || Number(duration) < 1}>
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
