import { Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { widgetRegistry } from "@/widgets/widgetRegistry";

interface AddWidgetPickerProps {
  /** Widget keys currently visible on the grid. */
  activeKeys: string[];
  onAdd: (widgetKey: string) => void;
}

export function AddWidgetPicker({ activeKeys, onAdd }: AddWidgetPickerProps) {
  const available = Object.entries(widgetRegistry).filter(
    ([key]) => !activeKeys.includes(key),
  );

  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={
          <Button>
            <Plus className="size-4" />
            Add widget
          </Button>
        }
      />
      <DropdownMenuContent align="end">
        {available.length === 0 && (
          <DropdownMenuItem disabled>All widgets are on the grid</DropdownMenuItem>
        )}
        {available.map(([key, def]) => (
          <DropdownMenuItem key={key} onClick={() => onAdd(key)}>
            <def.icon className="size-4" />
            {def.title}
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
