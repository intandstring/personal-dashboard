import { useState } from "react";
import {
  ChevronLeft,
  ChevronRight,
  EllipsisVertical,
  GripVertical,
  Pencil,
  Plus,
  Trash2,
} from "lucide-react";
import type { Pane } from "@/api/types/pane";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";

interface PaneTabsProps {
  panes: Pane[];
  activePaneId: number | null;
  /** Enabled-widget count on a pane, for the delete confirmation. */
  widgetCount: (paneId: number) => number;
  onSelect: (paneId: number) => void;
  onAdd: () => void;
  onRename: (pane: Pane) => void;
  onDelete: (pane: Pane) => void;
  /** Persist a new left-to-right order (full list of pane ids). */
  onReorder: (orderedIds: number[]) => void;
}

/** Move the item at `from` to `to`, returning a new array. */
function moveItem<T>(items: T[], from: number, to: number): T[] {
  const next = [...items];
  const [moved] = next.splice(from, 1);
  next.splice(to, 0, moved);
  return next;
}

export function PaneTabs({
  panes,
  activePaneId,
  widgetCount,
  onSelect,
  onAdd,
  onRename,
  onDelete,
  onReorder,
}: PaneTabsProps) {
  const canDelete = panes.length > 1;
  const canReorder = panes.length > 1;

  // A working copy of the order, non-null only mid-drag so the tabs preview the
  // drop spot; committed to the parent on drop and cleared back to props after.
  const [dragOrder, setDragOrder] = useState<Pane[] | null>(null);
  const [draggingId, setDraggingId] = useState<number | null>(null);
  const view = dragOrder ?? panes;

  const confirmDelete = (pane: Pane) => {
    const count = widgetCount(pane.id);
    const message =
      count > 0
        ? `Delete “${pane.name}”? Its ${count} widget${count === 1 ? "" : "s"} return to the Add-widget list.`
        : `Delete “${pane.name}”?`;
    if (window.confirm(message)) onDelete(pane);
  };

  /** Menu "Move left/right": shift a pane one slot and persist immediately. */
  const nudge = (pane: Pane, delta: -1 | 1) => {
    const from = panes.findIndex((p) => p.id === pane.id);
    const to = from + delta;
    if (from < 0 || to < 0 || to >= panes.length) return;
    onReorder(moveItem(panes, from, to).map((p) => p.id));
  };

  const onDragStart = (pane: Pane) => {
    setDraggingId(pane.id);
    setDragOrder(panes);
  };

  // Reorder live as the dragged tab passes over another one.
  const onDragEnterTab = (target: Pane) => {
    if (draggingId === null || target.id === draggingId) return;
    setDragOrder((order) => {
      const current = order ?? panes;
      const from = current.findIndex((p) => p.id === draggingId);
      const to = current.findIndex((p) => p.id === target.id);
      if (from < 0 || to < 0 || from === to) return current;
      return moveItem(current, from, to);
    });
  };

  const onDragEnd = () => {
    if (dragOrder) {
      const nextIds = dragOrder.map((p) => p.id);
      const changed = nextIds.some((id, i) => id !== panes[i]?.id);
      if (changed) onReorder(nextIds);
    }
    setDragOrder(null);
    setDraggingId(null);
  };

  return (
    <div className="flex items-center gap-1 overflow-x-auto border-b px-4 py-2">
      {view.map((pane) => {
        const active = pane.id === activePaneId;
        const index = view.findIndex((p) => p.id === pane.id);
        return (
          <div
            key={pane.id}
            draggable={canReorder}
            onDragStart={() => onDragStart(pane)}
            onDragEnter={() => onDragEnterTab(pane)}
            onDragOver={(e) => e.preventDefault()}
            onDragEnd={onDragEnd}
            className={`flex shrink-0 items-center rounded-md ${
              active ? "bg-secondary" : "hover:bg-secondary/60"
            } ${draggingId === pane.id ? "opacity-50" : ""}`}
          >
            {canReorder && (
              <GripVertical
                className="ml-1 size-3.5 shrink-0 cursor-grab text-muted-foreground/60"
                aria-hidden
              />
            )}
            <button
              type="button"
              onClick={() => onSelect(pane.id)}
              className={`px-2 py-1 text-sm ${
                canReorder ? "" : "rounded-l-md pl-3"
              } ${active ? "font-medium" : "text-muted-foreground"}`}
            >
              {pane.name}
            </button>
            <DropdownMenu>
              <DropdownMenuTrigger
                render={
                  <Button
                    variant="ghost"
                    size="icon"
                    className="size-6 text-muted-foreground"
                    aria-label={`${pane.name} pane options`}
                  >
                    <EllipsisVertical className="size-3.5" />
                  </Button>
                }
              />
              <DropdownMenuContent align="start">
                <DropdownMenuItem onClick={() => onRename(pane)}>
                  <Pencil className="size-4" />
                  Rename
                </DropdownMenuItem>
                {canReorder && (
                  <>
                    <DropdownMenuSeparator />
                    <DropdownMenuItem disabled={index === 0} onClick={() => nudge(pane, -1)}>
                      <ChevronLeft className="size-4" />
                      Move left
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      disabled={index === view.length - 1}
                      onClick={() => nudge(pane, 1)}
                    >
                      <ChevronRight className="size-4" />
                      Move right
                    </DropdownMenuItem>
                  </>
                )}
                <DropdownMenuSeparator />
                <DropdownMenuItem
                  disabled={!canDelete}
                  onClick={() => confirmDelete(pane)}
                  className="text-destructive"
                >
                  <Trash2 className="size-4" />
                  Delete
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          </div>
        );
      })}
      <Button
        variant="ghost"
        size="icon"
        className="size-7 shrink-0 text-muted-foreground"
        onClick={onAdd}
        aria-label="Add pane"
      >
        <Plus className="size-4" />
      </Button>
    </div>
  );
}
