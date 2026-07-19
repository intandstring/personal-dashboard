import { useState } from "react";
import { Pencil, Trash2 } from "lucide-react";
import {
  useCreateJournalEntry,
  useDeleteJournalEntry,
  useJournalEntries,
  useUpdateJournalEntry,
} from "@/api/journal";
import type { JournalEntry } from "@/api/types/journal";
import { Markdown } from "@/components/Markdown";
import { Button } from "@/components/ui/button";
import { Textarea } from "@/components/ui/textarea";

const isMac = typeof navigator !== "undefined" && /Mac|iPhone|iPad/.test(navigator.userAgent);
const SAVE_HINT = isMac ? "⌘↵" : "Ctrl+↵";

const isSaveShortcut = (e: React.KeyboardEvent) =>
  e.key === "Enter" && (e.metaKey || e.ctrlKey);

/**
 * Timestamps are true instants (unlike the plain calendar dates elsewhere), so
 * these do go through Date — rendered in local time, with the day named rather
 * than dated while it is still recent.
 */
function formatTimestamp(iso: string) {
  const d = new Date(iso);
  const now = new Date();
  const time = d.toLocaleTimeString(undefined, { hour: "2-digit", minute: "2-digit" });

  if (d.toDateString() === now.toDateString()) return `Today, ${time}`;
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);
  if (d.toDateString() === yesterday.toDateString()) return `Yesterday, ${time}`;

  const date = d.toLocaleDateString(undefined, {
    day: "numeric",
    month: "short",
    ...(d.getFullYear() === now.getFullYear() ? {} : { year: "numeric" }),
  });
  return `${date}, ${time}`;
}

export function JournalWidget() {
  const { data: entries } = useJournalEntries();
  const createEntry = useCreateJournalEntry();
  const [draft, setDraft] = useState("");

  const save = () => {
    const body = draft.trim();
    if (!body) return;
    createEntry.mutateAsync({ body }).then(() => setDraft(""));
  };

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex flex-col gap-1.5">
        <Textarea
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={(e) => {
            if (isSaveShortcut(e)) {
              e.preventDefault();
              save();
            }
          }}
          placeholder="Write an entry…"
          aria-label="New journal entry"
          className="min-h-16 resize-none"
        />
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs text-muted-foreground">
            Markdown · {SAVE_HINT} to save
          </span>
          <Button size="sm" onClick={save} disabled={!draft.trim() || createEntry.isPending}>
            Save
          </Button>
        </div>
      </div>
      <div className="min-h-0 flex-1 divide-y overflow-auto">
        {(entries ?? []).map((entry) => (
          <EntryRow key={entry.id} entry={entry} />
        ))}
        {entries?.length === 0 && (
          <p className="py-4 text-center text-sm text-muted-foreground">
            No entries yet — the box above is the whole ritual.
          </p>
        )}
      </div>
    </div>
  );
}

function EntryRow({ entry }: { entry: JournalEntry }) {
  const updateEntry = useUpdateJournalEntry();
  const deleteEntry = useDeleteJournalEntry();
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(entry.body);
  // Entries are writing, not data — losing one to a stray click would smart,
  // so the trash icon asks before it deletes.
  const [confirming, setConfirming] = useState(false);

  const startEdit = () => {
    setDraft(entry.body);
    setEditing(true);
  };

  const commit = () => {
    const body = draft.trim();
    if (!body) return;
    updateEntry.mutateAsync({ id: entry.id, request: { body } }).then(() => setEditing(false));
  };

  return (
    <div className="group py-2 first:pt-0">
      <div className="mb-1 flex items-center gap-1.5">
        <span className="text-xs text-muted-foreground">{formatTimestamp(entry.createdAt)}</span>
        {entry.updatedAt && <span className="text-xs text-muted-foreground/70">· edited</span>}
        <div
          className={`ml-auto flex items-center gap-0.5 transition-opacity focus-within:opacity-100 group-hover:opacity-100 ${
            confirming || editing ? "opacity-100" : "opacity-0"
          }`}
        >
          {editing ? (
            <>
              <Button
                size="sm"
                className="h-6 px-2 text-xs"
                onClick={commit}
                disabled={!draft.trim() || updateEntry.isPending}
              >
                Save
              </Button>
              <Button
                variant="ghost"
                size="sm"
                className="h-6 px-2 text-xs"
                onClick={() => setEditing(false)}
              >
                Cancel
              </Button>
            </>
          ) : confirming ? (
            <>
              <Button
                variant="destructive"
                size="sm"
                className="h-6 px-2 text-xs"
                onClick={() => deleteEntry.mutate(entry.id)}
              >
                Delete
              </Button>
              <Button
                variant="ghost"
                size="sm"
                className="h-6 px-2 text-xs"
                onClick={() => setConfirming(false)}
              >
                Cancel
              </Button>
            </>
          ) : (
            <>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label="Edit entry"
                onClick={startEdit}
              >
                <Pencil className="size-3.5" />
              </Button>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label="Delete entry"
                onClick={() => setConfirming(true)}
              >
                <Trash2 className="size-3.5" />
              </Button>
            </>
          )}
        </div>
      </div>
      {editing ? (
        <Textarea
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={(e) => {
            if (isSaveShortcut(e)) {
              e.preventDefault();
              commit();
            }
            if (e.key === "Escape") setEditing(false);
          }}
          aria-label="Edit journal entry"
          autoFocus
          className="min-h-20 resize-none"
        />
      ) : (
        <Markdown>{entry.body}</Markdown>
      )}
    </div>
  );
}
