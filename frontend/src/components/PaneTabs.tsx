import { EllipsisVertical, Pencil, Plus, Trash2 } from "lucide-react";
import type { Pane } from "@/api/types/pane";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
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
}

export function PaneTabs({
  panes,
  activePaneId,
  widgetCount,
  onSelect,
  onAdd,
  onRename,
  onDelete,
}: PaneTabsProps) {
  const canDelete = panes.length > 1;

  const confirmDelete = (pane: Pane) => {
    const count = widgetCount(pane.id);
    const message =
      count > 0
        ? `Delete “${pane.name}”? Its ${count} widget${count === 1 ? "" : "s"} return to the Add-widget list.`
        : `Delete “${pane.name}”?`;
    if (window.confirm(message)) onDelete(pane);
  };

  return (
    <div className="flex items-center gap-1 overflow-x-auto border-b px-4 py-2">
      {panes.map((pane) => {
        const active = pane.id === activePaneId;
        return (
          <div
            key={pane.id}
            className={`flex shrink-0 items-center rounded-md ${
              active ? "bg-secondary" : "hover:bg-secondary/60"
            }`}
          >
            <button
              type="button"
              onClick={() => onSelect(pane.id)}
              className={`rounded-l-md px-3 py-1 text-sm ${
                active ? "font-medium" : "text-muted-foreground"
              }`}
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
