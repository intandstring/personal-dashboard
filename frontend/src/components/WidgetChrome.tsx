import type { ReactNode } from "react";
import { X } from "lucide-react";
import type { LucideIcon } from "lucide-react";
import { Button } from "@/components/ui/button";

interface WidgetChromeProps {
  title: string;
  icon: LucideIcon;
  onRemove: () => void;
  /** Optional per-widget controls rendered in the title bar. */
  settings?: ReactNode;
  /** Optional "move to pane" control rendered before the remove button. */
  moveMenu?: ReactNode;
  children: ReactNode;
}

/** Card frame that every dashboard widget renders inside. */
export function WidgetChrome({
  title,
  icon: Icon,
  onRemove,
  settings,
  moveMenu,
  children,
}: WidgetChromeProps) {
  return (
    <div className="flex h-full flex-col overflow-hidden rounded-xl border bg-card text-card-foreground shadow-sm">
      <div className="widget-drag-handle flex cursor-move items-center gap-2 border-b px-3 py-2">
        <Icon className="size-4 text-muted-foreground" />
        <span className="text-sm font-medium">{title}</span>
        <div className="ml-auto flex items-center gap-1">
          {settings}
          {moveMenu}
          <Button
            variant="ghost"
            size="icon"
            className="size-6 text-muted-foreground hover:text-destructive"
            onClick={onRemove}
            onMouseDown={(e) => e.stopPropagation()}
            aria-label={`Remove ${title} widget`}
          >
            <X className="size-4" />
          </Button>
        </div>
      </div>
      <div className="min-h-0 flex-1 overflow-auto p-3">{children}</div>
    </div>
  );
}
