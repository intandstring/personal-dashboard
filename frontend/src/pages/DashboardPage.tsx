import React, { useCallback, useEffect, useRef, useState } from "react";
import GridLayout, { useContainerWidth } from "react-grid-layout";
import type { Layout } from "react-grid-layout";
import "react-grid-layout/css/styles.css";
import { useLayout, useSaveLayout } from "@/api/layout";
import type { WidgetLayout } from "@/api/types/layout";
import { AddWidgetPicker } from "@/components/AddWidgetPicker";
import { ThemeToggle } from "@/components/ThemeToggle";
import { WidgetChrome } from "@/components/WidgetChrome";
import { getWidgetDefinition } from "@/widgets/widgetRegistry";

const SAVE_DEBOUNCE_MS = 800;
const GRID_COLS = 12;

function toGridLayout(rows: WidgetLayout[]): Layout {
  return rows
    .filter((row) => row.enabled && getWidgetDefinition(row.widgetKey))
    .map((row) => ({ i: row.widgetKey, x: row.x, y: row.y, w: row.w, h: row.h }));
}

export function DashboardPage() {
  const { data, isLoading, isError } = useLayout();
  const saveLayout = useSaveLayout();
  const { width, containerRef, mounted } = useContainerWidth();

  // Local copy of all layout rows (including disabled ones); authoritative
  // after first load so grid interactions don't fight refetches.
  const [rows, setRows] = useState<WidgetLayout[] | null>(null);
  const saveTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (data && rows === null) setRows(data);
  }, [data, rows]);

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
      if (!rows) return;
      const next = rows.map((row) => {
        const item = layout.find((l) => l.i === row.widgetKey);
        return item ? { ...row, x: item.x, y: item.y, w: item.w, h: item.h } : row;
      });
      if (JSON.stringify(next) === JSON.stringify(rows)) return;
      persist(next, true);
    },
    [rows, persist],
  );

  const addWidget = useCallback(
    (widgetKey: string) => {
      if (!rows) return;
      const def = getWidgetDefinition(widgetKey);
      if (!def) return;
      const bottom = rows
        .filter((r) => r.enabled)
        .reduce((max, r) => Math.max(max, r.y + r.h), 0);
      const existing = rows.find((r) => r.widgetKey === widgetKey);
      const next = existing
        ? rows.map((r) => (r.widgetKey === widgetKey ? { ...r, enabled: true, x: 0, y: bottom } : r))
        : [
            ...rows,
            {
              widgetKey,
              x: 0,
              y: bottom,
              w: def.defaultSize.w,
              h: def.defaultSize.h,
              enabled: true,
            },
          ];
      persist(next, false);
    },
    [rows, persist],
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

  if (isLoading && !rows) {
    return <p className="p-8 text-muted-foreground">Loading dashboard…</p>;
  }
  if (isError && !rows) {
    return <p className="p-8 text-destructive">Failed to load the dashboard layout.</p>;
  }

  const visibleRows = (rows ?? []).filter(
    (row) => row.enabled && getWidgetDefinition(row.widgetKey),
  );

  return (
    <div className="min-h-screen bg-background text-foreground">
      <header className="flex items-center justify-between border-b px-6 py-4">
        <h1 className="text-xl font-semibold">Personal Dashboard</h1>
        <div className="flex items-center gap-2">
          <ThemeToggle />
          <AddWidgetPicker
            activeKeys={visibleRows.map((row) => row.widgetKey)}
            onAdd={addWidget}
          />
        </div>
      </header>
      <main className="p-4">
        {/* react-grid-layout ships React 19-style ref types; cast for React 18 */}
        <div ref={containerRef as React.RefObject<HTMLDivElement>}>
        {visibleRows.length === 0 ? (
          <p className="p-8 text-center text-muted-foreground">
            No widgets yet — use “Add widget” to get started.
          </p>
        ) : (
          mounted && (
            <GridLayout
              width={width}
              layout={toGridLayout(rows ?? [])}
              gridConfig={{ cols: GRID_COLS, rowHeight: 90 }}
              dragConfig={{ handle: ".widget-drag-handle" }}
              onLayoutChange={onLayoutChange}
            >
              {visibleRows.map((row) => {
                const def = getWidgetDefinition(row.widgetKey)!;
                const Widget = def.component;
                return (
                  <div key={row.widgetKey}>
                    <WidgetChrome
                      title={def.title}
                      icon={def.icon}
                      onRemove={() => removeWidget(row.widgetKey)}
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
    </div>
  );
}
