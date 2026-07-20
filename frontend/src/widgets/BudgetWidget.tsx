import { useMemo, useState } from "react";
import { ChartPie, ChevronLeft, ChevronRight, List, Plus } from "lucide-react";
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts";
import {
  useBudgetCategories,
  useBudgetEntries,
  useCreateBudgetEntry,
  useDeleteBudgetEntry,
  useUpdateBudgetEntry,
} from "@/api/budget";
import type { BudgetCategoryValue, BudgetEntry, BudgetEntryRequest } from "@/api/types/budget";
import { lookupIcon } from "./lookupIcons";
import { tooltipTheme } from "./chartTheme";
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
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

/**
 * Palette slot names (stored per category in budget_category.color) resolved
 * to CSS variables, so each theme supplies its own validated hex. In code for
 * the same reason as lookupIcons: the values must exist in the stylesheet.
 */
const SLICE_COLORS: Record<string, string> = {
  blue: "var(--budget-blue)",
  green: "var(--budget-green)",
  magenta: "var(--budget-magenta)",
  yellow: "var(--budget-yellow)",
  aqua: "var(--budget-aqua)",
  orange: "var(--budget-orange)",
};
const NEUTRAL_SLICE = "var(--budget-gray)";

/** A pie stops being readable past this many slices; the tail folds into one. */
const MAX_SLICES = 6;

const MONTHS = ["January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"];

function pad(n: number) {
  return String(n).padStart(2, "0");
}

/** First/last day of a month held as {year, month0}. */
function monthRange(year: number, month0: number) {
  const last = new Date(year, month0 + 1, 0).getDate();
  const prefix = `${year}-${pad(month0 + 1)}`;
  return { from: `${prefix}-01`, to: `${prefix}-${pad(last)}` };
}

const money = (n: number) =>
  n.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export function BudgetWidget() {
  const [view, setView] = useState<"list" | "pie">("list");
  const [cursor, setCursor] = useState(() => {
    const now = new Date();
    return { year: now.getFullYear(), month0: now.getMonth() };
  });
  const [dialog, setDialog] = useState<BudgetEntry | null | "new">(null);

  const { from, to } = monthRange(cursor.year, cursor.month0);
  const { data: entries } = useBudgetEntries(from, to);
  const { data: categories } = useBudgetCategories();
  const byCode = useMemo(
    () => new Map((categories ?? []).map((c) => [c.code, c])),
    [categories],
  );

  const step = (delta: number) =>
    setCursor(({ year, month0 }) => {
      const d = new Date(year, month0 + delta, 1);
      return { year: d.getFullYear(), month0: d.getMonth() };
    });

  const totals = useMemo(() => {
    let income = 0;
    let expenses = 0;
    for (const e of entries ?? []) {
      if (byCode.get(e.category)?.isIncome) income += e.amount;
      else expenses += e.amount;
    }
    return { income, expenses, net: income - expenses };
  }, [entries, byCode]);

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
        <div className="flex items-center">
          <Button variant="ghost" size="icon-sm" aria-label="Previous month" onClick={() => step(-1)}>
            <ChevronLeft className="size-4" />
          </Button>
          <span className="min-w-24 text-center text-sm font-medium">
            {MONTHS[cursor.month0]} {cursor.year}
          </span>
          <Button variant="ghost" size="icon-sm" aria-label="Next month" onClick={() => step(1)}>
            <ChevronRight className="size-4" />
          </Button>
        </div>
        <div className="ml-auto flex items-center gap-1.5">
          <Tabs value={view} onValueChange={(v) => setView(v as "list" | "pie")}>
            <TabsList>
              <TabsTrigger value="list" aria-label="List view">
                <List className="size-4" />
              </TabsTrigger>
              <TabsTrigger value="pie" aria-label="Chart view">
                <ChartPie className="size-4" />
              </TabsTrigger>
            </TabsList>
          </Tabs>
          <Button size="sm" onClick={() => setDialog("new")}>
            <Plus className="size-4" />
            Add
          </Button>
        </div>
      </div>

      <div className="flex items-baseline gap-3 text-xs text-muted-foreground">
        <span>In <span className="font-medium text-green-700 dark:text-green-400">+{money(totals.income)}</span></span>
        <span>Out <span className="font-medium text-foreground">−{money(totals.expenses)}</span></span>
        <span className="ml-auto">
          Net{" "}
          <span
            className={`font-medium ${
              totals.net >= 0
                ? "text-green-700 dark:text-green-400"
                : "text-red-700 dark:text-red-400"
            }`}
          >
            {totals.net < 0 ? "−" : "+"}{money(Math.abs(totals.net))}
          </span>
        </span>
      </div>

      <div className="min-h-0 flex-1 overflow-auto">
        {view === "list" ? (
          <EntryList entries={entries ?? []} byCode={byCode} onEdit={setDialog} />
        ) : (
          <ExpensePie entries={entries ?? []} byCode={byCode} total={totals.expenses} />
        )}
      </div>

      <EntryDialog
        dialog={dialog}
        categories={categories ?? []}
        defaultDate={`${cursor.year}-${pad(cursor.month0 + 1)}-${pad(
          Math.min(new Date().getDate(), new Date(cursor.year, cursor.month0 + 1, 0).getDate()),
        )}`}
        onClose={() => setDialog(null)}
      />
    </div>
  );
}

function EntryList({
  entries,
  byCode,
  onEdit,
}: {
  entries: BudgetEntry[];
  byCode: Map<string, BudgetCategoryValue>;
  onEdit: (entry: BudgetEntry) => void;
}) {
  if (entries.length === 0) {
    return (
      <p className="py-4 text-center text-sm text-muted-foreground">
        Nothing this month — add income or an expense.
      </p>
    );
  }
  return (
    <ul className="divide-y">
      {entries.map((entry) => {
        const category = byCode.get(entry.category);
        const Icon = lookupIcon(category?.icon);
        const income = category?.isIncome ?? false;
        const [, m, d] = entry.date.split("-").map(Number);
        return (
          <li key={entry.id}>
            {/* The whole row is the edit target, like calendar events. */}
            <button
              type="button"
              onClick={() => onEdit(entry)}
              className="flex w-full items-center gap-2 py-1.5 text-left text-sm hover:bg-accent/50"
            >
              <Icon className="size-4 shrink-0 text-muted-foreground" />
              <span className="min-w-0 flex-1">
                <span className="block truncate">{entry.note || (category?.label ?? entry.category)}</span>
                <span className="block text-xs text-muted-foreground">
                  {category?.label} · {d}/{m}
                </span>
              </span>
              <span
                className={`shrink-0 tabular-nums ${
                  income ? "font-medium text-green-700 dark:text-green-400" : ""
                }`}
              >
                {income ? "+" : "−"}{money(entry.amount)}
              </span>
            </button>
          </li>
        );
      })}
    </ul>
  );
}

/**
 * Expenses by category. Slices sit in the categories' fixed order with a 2px
 * card-colored gap between them; identity comes from the legend (swatch +
 * label + amount), never color alone, and the list toggle is the table view.
 * Categories past the slice cap fold into a neutral "Other".
 */
function ExpensePie({
  entries,
  byCode,
  total,
}: {
  entries: BudgetEntry[];
  byCode: Map<string, BudgetCategoryValue>;
  total: number;
}) {
  const slices = useMemo(() => {
    const sums = new Map<string, number>();
    for (const e of entries) {
      if (byCode.get(e.category)?.isIncome) continue;
      sums.set(e.category, (sums.get(e.category) ?? 0) + e.amount);
    }
    // Categories keep their lookup order, so slice colors never depend on rank.
    const ordered = [...byCode.values()]
      .filter((c) => sums.has(c.code))
      .map((c) => ({
        name: c.label,
        value: sums.get(c.code)!,
        fill: (c.color && SLICE_COLORS[c.color]) || NEUTRAL_SLICE,
      }));
    if (ordered.length <= MAX_SLICES) return ordered;
    const kept = ordered.slice(0, MAX_SLICES - 1);
    const rest = ordered.slice(MAX_SLICES - 1).reduce((s, x) => s + x.value, 0);
    return [...kept, { name: "Other", value: rest, fill: NEUTRAL_SLICE }];
  }, [entries, byCode]);

  if (slices.length === 0) {
    return (
      <p className="py-4 text-center text-sm text-muted-foreground">
        No expenses this month to chart.
      </p>
    );
  }

  return (
    <div className="flex h-full min-h-0 flex-col">
      <div className="min-h-24 flex-1">
        <ResponsiveContainer width="100%" height="100%">
          <PieChart>
            <Pie
              data={slices}
              dataKey="value"
              nameKey="name"
              innerRadius="55%"
              outerRadius="90%"
              stroke="var(--card)"
              strokeWidth={2}
              isAnimationActive={false}
            >
              {slices.map((s) => (
                <Cell key={s.name} fill={s.fill} />
              ))}
            </Pie>
            <Tooltip
              {...tooltipTheme}
              formatter={(value, name) => [
                `${money(Number(value))} (${Math.round((Number(value) / total) * 100)}%)`,
                String(name),
              ]}
            />
          </PieChart>
        </ResponsiveContainer>
      </div>
      <ul className="grid grid-cols-2 gap-x-3 text-xs">
        {slices.map((s) => (
          <li key={s.name} className="flex items-center gap-1.5 py-0.5">
            <span
              className="size-2.5 shrink-0 rounded-full"
              style={{ background: s.fill }}
              aria-hidden
            />
            <span className="min-w-0 flex-1 truncate text-muted-foreground">{s.name}</span>
            <span className="tabular-nums">{money(s.value)}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

function EntryDialog({
  dialog,
  categories,
  defaultDate,
  onClose,
}: {
  dialog: BudgetEntry | null | "new";
  categories: BudgetCategoryValue[];
  defaultDate: string;
  onClose: () => void;
}) {
  const createEntry = useCreateBudgetEntry();
  const updateEntry = useUpdateBudgetEntry();
  const deleteEntry = useDeleteBudgetEntry();

  const editing = dialog !== null && dialog !== "new" ? dialog : null;
  const open = dialog !== null;
  const defaultCategory = categories.find((c) => c.isDefault)?.code ?? "";

  const [category, setCategory] = useState("");
  const [amount, setAmount] = useState("");
  const [date, setDate] = useState("");
  const [note, setNote] = useState("");
  const [lastKey, setLastKey] = useState("");

  // Re-seed form state when the dialog opens for a different target; the
  // category list arrives asynchronously, so key on its default too.
  const key = `${open}-${editing?.id ?? "new"}-${defaultDate}-${defaultCategory}`;
  if (open && key !== lastKey) {
    setLastKey(key);
    setCategory(editing?.category ?? defaultCategory);
    setAmount(editing ? String(editing.amount) : "");
    setDate(editing?.date ?? defaultDate);
    setNote(editing?.note ?? "");
  }

  const save = () => {
    const request: BudgetEntryRequest = {
      category,
      amount: Number(amount),
      date,
      note: note.trim() || null,
    };
    const action = editing
      ? updateEntry.mutateAsync({ id: editing.id, request })
      : createEntry.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing) deleteEntry.mutateAsync(editing.id).then(onClose);
  };

  const income = categories.filter((c) => c.isIncome);
  const expense = categories.filter((c) => !c.isIncome);

  const chip = (c: BudgetCategoryValue) => {
    const Icon = lookupIcon(c.icon);
    return (
      <Button
        key={c.code}
        type="button"
        variant={category === c.code ? "default" : "outline"}
        size="sm"
        aria-pressed={category === c.code}
        onClick={() => setCategory(c.code)}
      >
        <Icon className="size-4" />
        {c.label}
      </Button>
    );
  };

  return (
    <Dialog open={open} onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit entry" : "Add entry"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label>Category</Label>
            <div className="flex flex-wrap gap-1.5">{expense.map(chip)}</div>
            <div className="flex flex-wrap gap-1.5">{income.map(chip)}</div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="grid gap-2">
              <Label htmlFor="budget-amount">Amount</Label>
              <Input
                id="budget-amount"
                type="number"
                min={0.01}
                step={0.01}
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                placeholder="0.00"
              />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="budget-date">Date</Label>
              <Input
                id="budget-date"
                type="date"
                value={date}
                onChange={(e) => setDate(e.target.value)}
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="budget-note">
              Note <span className="font-normal text-muted-foreground">— optional</span>
            </Label>
            <Input
              id="budget-note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="e.g. weekly shop"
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
          <Button onClick={save} disabled={!category || !date || !(Number(amount) > 0)}>
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
