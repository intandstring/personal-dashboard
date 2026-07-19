import { useState } from "react";
import { Pencil, Plus, TrendingUp } from "lucide-react";
import {
  useCreateGoal,
  useDeleteGoal,
  useGoalStatuses,
  useGoals,
  useLogGoalProgress,
  useUpdateGoal,
} from "@/api/goals";
import { defaultCode } from "@/api/types/lookup";
import type { Goal, GoalRequest, GoalStatus } from "@/api/types/goals";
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

export function GoalsWidget() {
  const { data: goals, isLoading } = useGoals();
  const [editTarget, setEditTarget] = useState<Goal | null | "new">(null);
  const [logTarget, setLogTarget] = useState<Goal | null>(null);

  const active = (goals ?? []).filter((g) => g.status === "ACTIVE");

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex justify-end">
        <Button size="sm" onClick={() => setEditTarget("new")}>
          <Plus className="size-4" />
          Add goal
        </Button>
      </div>
      <div className="min-h-0 flex-1 overflow-auto">
        {isLoading && <p className="text-sm text-muted-foreground">Loading…</p>}
        {!isLoading && active.length === 0 && (
          <p className="text-sm text-muted-foreground">No active goals yet.</p>
        )}
        <ul className="flex flex-col gap-3">
          {active.map((goal) => {
            const pct = goal.targetValue > 0
              ? Math.min(100, Math.round((goal.currentValue / goal.targetValue) * 100))
              : 0;
            return (
              <li key={goal.id} className="rounded-lg border p-3">
                <div className="mb-1 flex items-center justify-between gap-2">
                  <p className="truncate text-sm font-medium">{goal.title}</p>
                  <div className="flex shrink-0 items-center gap-1">
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label={`Log progress for ${goal.title}`}
                      title="Log progress"
                      onClick={() => setLogTarget(goal)}
                    >
                      <TrendingUp className="size-3.5" />
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label={`Edit ${goal.title}`}
                      onClick={() => setEditTarget(goal)}
                    >
                      <Pencil className="size-3.5" />
                    </Button>
                  </div>
                </div>
                <div className="h-2 overflow-hidden rounded-full bg-muted">
                  <div
                    className="h-full rounded-full bg-primary transition-all"
                    style={{ width: `${pct}%` }}
                  />
                </div>
                <p className="mt-1 text-xs text-muted-foreground">
                  {goal.currentValue} / {goal.targetValue}
                  {goal.unit ? ` ${goal.unit}` : ""} · {pct}%
                  {goal.deadline ? ` · due ${goal.deadline}` : ""}
                </p>
              </li>
            );
          })}
        </ul>
      </div>
      <GoalDialog goal={editTarget} onClose={() => setEditTarget(null)} />
      <LogProgressDialog goal={logTarget} onClose={() => setLogTarget(null)} />
    </div>
  );
}

const selectClass =
  "h-8 rounded-lg border border-input bg-transparent px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50";

function GoalDialog({ goal, onClose }: { goal: Goal | null | "new"; onClose: () => void }) {
  const createGoal = useCreateGoal();
  const updateGoal = useUpdateGoal();
  const deleteGoal = useDeleteGoal();
  const { data: statuses } = useGoalStatuses();
  const defaultStatus = defaultCode(statuses);

  const editing = goal !== null && goal !== "new" ? goal : null;
  const open = goal !== null;

  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [target, setTarget] = useState("100");
  const [current, setCurrent] = useState("0");
  const [unit, setUnit] = useState("");
  const [deadline, setDeadline] = useState("");
  const [status, setStatus] = useState<GoalStatus>("");
  const [lastKey, setLastKey] = useState("");

  // Status list arrives asynchronously, so key on it too.
  const key = `${open}-${editing?.id ?? "new"}-${defaultStatus}`;
  if (open && key !== lastKey) {
    setLastKey(key);
    setTitle(editing?.title ?? "");
    setDescription(editing?.description ?? "");
    setTarget(String(editing?.targetValue ?? 100));
    setCurrent(String(editing?.currentValue ?? 0));
    setUnit(editing?.unit ?? "");
    setDeadline(editing?.deadline ?? "");
    setStatus(editing?.status ?? defaultStatus);
  }

  const save = () => {
    const request: GoalRequest = {
      title: title.trim(),
      description: description || null,
      targetValue: Number(target) || 0,
      currentValue: Number(current) || 0,
      unit: unit.trim() || null,
      deadline: deadline || null,
      status,
    };
    const action = editing
      ? updateGoal.mutateAsync({ id: editing.id, request })
      : createGoal.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing) deleteGoal.mutateAsync(editing.id).then(onClose);
  };

  return (
    <Dialog open={open} onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit goal" : "Add goal"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="goal-title">Title</Label>
            <Input id="goal-title" value={title} onChange={(e) => setTitle(e.target.value)} />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="goal-description">Description</Label>
            <Textarea
              id="goal-description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional"
            />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="goal-target">Target</Label>
              <Input
                id="goal-target"
                type="number"
                min={0}
                value={target}
                onChange={(e) => setTarget(e.target.value)}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="goal-current">Current</Label>
              <Input
                id="goal-current"
                type="number"
                min={0}
                value={current}
                onChange={(e) => setCurrent(e.target.value)}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="goal-unit">Unit</Label>
              <Input
                id="goal-unit"
                value={unit}
                onChange={(e) => setUnit(e.target.value)}
                placeholder="km, books…"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="goal-deadline">Deadline</Label>
              <Input
                id="goal-deadline"
                type="date"
                value={deadline}
                onChange={(e) => setDeadline(e.target.value)}
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="goal-status">Status</Label>
              <select
                id="goal-status"
                className={selectClass}
                value={status}
                onChange={(e) => setStatus(e.target.value as GoalStatus)}
              >
                {(statuses ?? []).map((s) => (
                  <option key={s.code} value={s.code}>
                    {s.label}
                  </option>
                ))}
              </select>
            </div>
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
          <Button onClick={save} disabled={!title.trim() || Number(target) <= 0}>
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

function LogProgressDialog({ goal, onClose }: { goal: Goal | null; onClose: () => void }) {
  const logProgress = useLogGoalProgress();
  const [value, setValue] = useState("");
  const [note, setNote] = useState("");
  const [lastKey, setLastKey] = useState("");

  const key = goal ? `log-${goal.id}` : "";
  if (goal && key !== lastKey) {
    setLastKey(key);
    setValue(String(goal.currentValue));
    setNote("");
  }

  const save = () => {
    if (!goal) return;
    logProgress
      .mutateAsync({ goalId: goal.id, request: { value: Number(value) || 0, note: note || null } })
      .then(() => {
        setLastKey("");
        onClose();
      });
  };

  return (
    <Dialog open={goal !== null} onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Log progress{goal ? ` — ${goal.title}` : ""}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="progress-value">
              New value{goal?.unit ? ` (${goal.unit})` : ""}
            </Label>
            <Input
              id="progress-value"
              type="number"
              min={0}
              value={value}
              onChange={(e) => setValue(e.target.value)}
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="progress-note">Note</Label>
            <Input
              id="progress-note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Optional"
            />
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={save} disabled={value === ""}>
            Log
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
