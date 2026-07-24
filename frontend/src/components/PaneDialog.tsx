import { useState } from "react";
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

export interface PaneDialogState {
  open: boolean;
  /** Pane being renamed, or null when creating a new one. */
  paneId: number | null;
  name: string;
}

export const PANE_DIALOG_CLOSED: PaneDialogState = { open: false, paneId: null, name: "" };

/** One text field, used for both creating a pane and renaming one. */
export function PaneDialog({
  dialog,
  onSubmit,
  onClose,
}: {
  dialog: PaneDialogState;
  onSubmit: (name: string) => void;
  onClose: () => void;
}) {
  const editing = dialog.paneId !== null;
  const [name, setName] = useState("");
  const [lastKey, setLastKey] = useState("");

  // Closing clears the seed key, so reopening always re-seeds instead of
  // keeping the last one's typed-in values.
  if (!dialog.open && lastKey !== "") setLastKey("");
  const key = `${dialog.open}-${dialog.paneId ?? "new"}-${dialog.name}`;
  if (dialog.open && key !== lastKey) {
    setLastKey(key);
    setName(dialog.name);
  }

  const save = () => {
    const trimmed = name.trim();
    if (trimmed) onSubmit(trimmed);
  };

  return (
    <Dialog open={dialog.open} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Rename pane" : "New pane"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-2">
          <Label htmlFor="pane-name">Name</Label>
          <Input
            id="pane-name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && save()}
            placeholder="e.g. Fitness"
            maxLength={64}
            autoFocus
          />
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={onClose}>
            Cancel
          </Button>
          <Button onClick={save} disabled={!name.trim()}>
            {editing ? "Save" : "Create"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
