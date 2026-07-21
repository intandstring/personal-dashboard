import { Navigation } from "lucide-react";
import type { WidgetLayout } from "@/api/types/layout";
import type { Pane } from "@/api/types/pane";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { getWidgetDefinition } from "@/widgets/widgetRegistry";

interface JumpToWidgetPickerProps {
  panes: Pane[];
  rows: WidgetLayout[];
  /** Switch the active pane to the one holding the clicked widget. */
  onJump: (paneId: number) => void;
}

/**
 * Lists every deployed widget grouped by its pane; clicking one flips to that
 * pane. Navigation only — it does not scroll to or focus the widget.
 */
export function JumpToWidgetPicker({ panes, rows, onJump }: JumpToWidgetPickerProps) {
  const enabled = rows.filter((r) => r.enabled && getWidgetDefinition(r.widgetKey));
  const groups = panes
    .map((pane) => ({
      pane,
      widgets: enabled.filter((r) => r.paneId === pane.id),
    }))
    .filter((g) => g.widgets.length > 0);

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={
          <Button variant="outline">
            <Navigation className="size-4" />
            Jump to widget
          </Button>
        }
      />
      <DropdownMenuContent align="end" className="max-h-96 overflow-y-auto">
        {groups.length === 0 && (
          <DropdownMenuItem disabled>No widgets deployed yet</DropdownMenuItem>
        )}
        {groups.map((group, i) => (
          <DropdownMenuGroup key={group.pane.id}>
            {i > 0 && <DropdownMenuSeparator />}
            <DropdownMenuLabel className="text-muted-foreground">
              {group.pane.name}
            </DropdownMenuLabel>
            {group.widgets.map((row) => {
              const def = getWidgetDefinition(row.widgetKey)!;
              return (
                <DropdownMenuItem key={row.widgetKey} onClick={() => onJump(row.paneId)}>
                  <def.icon className="size-4" />
                  {def.title}
                </DropdownMenuItem>
              );
            })}
          </DropdownMenuGroup>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
