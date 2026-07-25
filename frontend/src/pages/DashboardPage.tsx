import { useCallback, useEffect, useRef, useState } from "react";
import GridLayout from "react-grid-layout";
import type { Layout } from "react-grid-layout";
import "react-grid-layout/css/styles.css";
import { FolderInput } from "lucide-react";
import { useLayout, useSaveLayout } from "@/api/layout";
import {
  useCreatePane,
  useDeletePane,
  usePanes,
  useRenamePane,
  useReorderPanes,
} from "@/api/panes";
import type { WidgetLayout } from "@/api/types/layout";
import type { Pane } from "@/api/types/pane";
import { AddWidgetPicker } from "@/components/AddWidgetPicker";
import { JumpToWidgetPicker } from "@/components/JumpToWidgetPicker";
import { PANE_DIALOG_CLOSED, PaneDialog, type PaneDialogState } from "@/components/PaneDialog";
import { PaneTabs } from "@/components/PaneTabs";
import { ThemeToggle } from "@/components/ThemeToggle";
import { WidgetChrome } from "@/components/WidgetChrome";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { useElementWidth } from "@/hooks/useElementWidth";
import { getWidgetDefinition } from "@/widgets/widgetRegistry";

const SAVE_DEBOUNCE_MS = 800;
const GRID_COLS = 12;
const ACTIVE_PANE_KEY = "active-pane";

function toGridLayout(rows: WidgetLayout[]): Layout {
  return rows.map((row) => ({ i: row.widgetKey, x: row.x, y: row.y, w: row.w, h: row.h }));
}

/** Bottom edge of a pane's enabled widgets, for placing the next one. */
function paneBottom(rows: WidgetLayout[], paneId: number): number {
  return rows
    .filter((r) => r.enabled && r.paneId === paneId)
    .reduce((max, r) => Math.max(max, r.y + r.h), 0);
}

/** A widget's per-widget "Move to pane" menu (rendered only when >1 pane exists). */
function MoveToPaneMenu({
  panes,
  currentPaneId,
  onMove,
}: {
  panes: Pane[];
  currentPaneId: number;
  onMove: (paneId: number) => void;
}) {
  const targets = panes.filter((p) => p.id !== currentPaneId);
  if (targets.length === 0) return null;
  return (
    <DropdownMenu>
      <DropdownMenuTrigger
        render={
          <Button
            variant="ghost"
            size="icon"
            className="size-6 text-muted-foreground"
            onMouseDown={(e) => e.stopPropagation()}
            aria-label="Move widget to another pane"
          >
            <FolderInput className="size-4" />
          </Button>
        }
      />
      <DropdownMenuContent align="end" onMouseDown={(e) => e.stopPropagation()}>
        <DropdownMenuGroup>
          <DropdownMenuLabel className="text-muted-foreground">Move to pane</DropdownMenuLabel>
          {targets.map((pane) => (
            <DropdownMenuItem key={pane.id} onClick={() => onMove(pane.id)}>
              {pane.name}
            </DropdownMenuItem>
          ))}
        </DropdownMenuGroup>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

export function DashboardPage() {
  const { data, isLoading, isError } = useLayout();
  const { data: panes } = usePanes();
  const saveLayout = useSaveLayout();
  const createPane = useCreatePane();
  const renamePane = useRenamePane();
  const deletePane = useDeletePane();
  const reorderPanes = useReorderPanes();
  const { ref: containerRef, width } = useElementWidth<HTMLDivElement>();

  // Local copy of all layout rows (including disabled ones); authoritative
  // after first load so grid interactions don't fight refetches.
  const [rows, setRows] = useState<WidgetLayout[] | null>(null);
  const [activePaneId, setActivePaneId] = useState<number | null>(null);
  const [paneDialog, setPaneDialog] = useState<PaneDialogState>(PANE_DIALOG_CLOSED);
  const saveTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (data && rows === null) setRows(data);
  }, [data, rows]);

  // Keep the active pane valid: prefer the stored choice, else the first pane.
  useEffect(() => {
    if (!panes || panes.length === 0) return;
    setActivePaneId((current) => {
      if (current !== null && panes.some((p) => p.id === current)) return current;
      const stored = Number(localStorage.getItem(ACTIVE_PANE_KEY));
      return panes.some((p) => p.id === stored) ? stored : panes[0].id;
    });
  }, [panes]);

  useEffect(() => {
    if (activePaneId !== null) localStorage.setItem(ACTIVE_PANE_KEY, String(activePaneId));
  }, [activePaneId]);

  useEffect(() => {
    return () => {
      if (saveTimer.current) clearTimeout(saveTimer.current);
    };
  }, []);

  const persist = useCallback(
    (next: WidgetLayout[], debounce: boolean) => {
      setRows(next);
      if (saveTimer.current) clearTimeout(saveTimer.current);
      if (debounce) {
        saveTimer.current = setTimeout(() => saveLayout.mutate(next), SAVE_DEBOUNCE_MS);
      } else {
        saveLayout.mutate(next);
      }
    },
    [saveLayout],
  );

  const onLayoutChange = useCallback(
    (layout: Layout) => {
      if (!rows || activePaneId === null) return;
      // Only rows on the active pane are on the grid; others pass through.
      const next = rows.map((row) => {
        if (row.paneId !== activePaneId) return row;
        const item = layout.find((l) => l.i === row.widgetKey);
        return item ? { ...row, x: item.x, y: item.y, w: item.w, h: item.h } : row;
      });
      if (JSON.stringify(next) === JSON.stringify(rows)) return;
      persist(next, true);
    },
    [rows, activePaneId, persist],
  );

  const addWidget = useCallback(
    (widgetKey: string) => {
      if (!rows || activePaneId === null) return;
      const def = getWidgetDefinition(widgetKey);
      if (!def) return;
      const y = paneBottom(rows, activePaneId);
      const existing = rows.find((r) => r.widgetKey === widgetKey);
      const next = existing
        ? rows.map((r) =>
            r.widgetKey === widgetKey
              ? { ...r, enabled: true, paneId: activePaneId, x: 0, y }
              : r,
          )
        : [
            ...rows,
            {
              widgetKey,
              paneId: activePaneId,
              x: 0,
              y,
              w: def.defaultSize.w,
              h: def.defaultSize.h,
              enabled: true,
            },
          ];
      persist(next, false);
    },
    [rows, activePaneId, persist],
  );

  const removeWidget = useCallback(
    (widgetKey: string) => {
      if (!rows) return;
      persist(
        rows.map((r) => (r.widgetKey === widgetKey ? { ...r, enabled: false } : r)),
        false,
      );
    },
    [rows, persist],
  );

  const moveWidget = useCallback(
    (widgetKey: string, targetPaneId: number) => {
      if (!rows) return;
      const y = paneBottom(rows, targetPaneId);
      persist(
        rows.map((r) =>
          r.widgetKey === widgetKey ? { ...r, paneId: targetPaneId, x: 0, y } : r,
        ),
        false,
      );
    },
    [rows, persist],
  );

  const submitPaneDialog = (name: string) => {
    if (paneDialog.paneId !== null) {
      renamePane.mutate({ id: paneDialog.paneId, name });
    } else {
      createPane.mutate(name, {
        onSuccess: (pane) => setActivePaneId(pane.id),
      });
    }
    setPaneDialog(PANE_DIALOG_CLOSED);
  };

  const onDeletePane = (pane: Pane) => {
    deletePane.mutate(pane.id);
    // Drop the deleted pane's rows locally so they don't re-save to a dead pane.
    setRows((prev) => (prev ? prev.filter((r) => r.paneId !== pane.id) : prev));
    if (pane.id === activePaneId && panes) {
      const remaining = panes.find((p) => p.id !== pane.id);
      setActivePaneId(remaining ? remaining.id : null);
    }
  };

  if (isLoading && !rows) {
    return <p className="p-8 text-muted-foreground">Loading dashboard…</p>;
  }
  if (isError && !rows) {
    return <p className="p-8 text-destructive">Failed to load the dashboard layout.</p>;
  }

  const allRows = rows ?? [];
  const registered = (r: WidgetLayout) => getWidgetDefinition(r.widgetKey);
  const globalActiveKeys = allRows.filter((r) => r.enabled && registered(r)).map((r) => r.widgetKey);
  const paneRows = allRows.filter(
    (row) => row.enabled && row.paneId === activePaneId && registered(row),
  );
  const widgetCount = (paneId: number) =>
    allRows.filter((r) => r.enabled && r.paneId === paneId && registered(r)).length;

  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="flex items-center justify-between border-b px-6 py-4">
        <h1 className="text-xl font-semibold">Personal Dashboard</h1>
        <div className="flex items-center gap-2">
          <ThemeToggle />
          <JumpToWidgetPicker
            panes={panes ?? []}
            rows={allRows}
            onJump={(paneId) => setActivePaneId(paneId)}
          />
          <AddWidgetPicker activeKeys={globalActiveKeys} onAdd={addWidget} />
        </div>
      </header>
      {panes && panes.length > 0 && (
        <PaneTabs
          panes={panes}
          activePaneId={activePaneId}
          widgetCount={widgetCount}
          onSelect={setActivePaneId}
          onAdd={() => setPaneDialog({ open: true, paneId: null, name: "" })}
          onRename={(pane) => setPaneDialog({ open: true, paneId: pane.id, name: pane.name })}
          onDelete={onDeletePane}
          onReorder={(orderedIds) => reorderPanes.mutate(orderedIds)}
        />
      )}
      <main className="p-4">
        <div ref={containerRef}>
          {paneRows.length === 0 ? (
            <p className="p-8 text-center text-muted-foreground">
              No widgets on this pane yet — use “Add widget” to get started.
            </p>
          ) : (
            width > 0 && (
              <GridLayout
                width={width}
                layout={toGridLayout(paneRows)}
                gridConfig={{ cols: GRID_COLS, rowHeight: 90 }}
                dragConfig={{ handle: ".widget-drag-handle" }}
                onLayoutChange={onLayoutChange}
              >
                {paneRows.map((row) => {
                  const def = getWidgetDefinition(row.widgetKey)!;
                  const Widget = def.component;
                  return (
                    <div key={row.widgetKey}>
                      <WidgetChrome
                        title={def.title}
                        icon={def.icon}
                        onRemove={() => removeWidget(row.widgetKey)}
                        moveMenu={
                          <MoveToPaneMenu
                            panes={panes ?? []}
                            currentPaneId={row.paneId}
                            onMove={(paneId) => moveWidget(row.widgetKey, paneId)}
                          />
                        }
                      >
                        <Widget />
                      </WidgetChrome>
                    </div>
                  );
                })}
              </GridLayout>
            )
          )}
        </div>
      </main>
      <PaneDialog
        dialog={paneDialog}
        onSubmit={submitPaneDialog}
        onClose={() => setPaneDialog(PANE_DIALOG_CLOSED)}
      />
    </div>
  );
}
