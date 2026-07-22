import { useMemo, useState } from "react";
import { ExternalLink, Pencil, Plus, Trash2 } from "lucide-react";
import { useDeleteLink, useLinks } from "@/api/links";
import type { Link, Tag } from "@/api/types/links";
import { paletteColor, paletteInk } from "@/lib/palette";
import { LINK_DIALOG_CLOSED, LinkDialog, type LinkDialogState } from "./LinkDialog";
import { Button } from "@/components/ui/button";

/** Host shown beside the name; falls back to nothing on an unparseable URL. */
function hostOf(url: string): string {
  try {
    return new URL(url).hostname.replace(/^www\./, "");
  } catch {
    return "";
  }
}

export function LinksWidget() {
  const { data: links } = useLinks();
  const [dialog, setDialog] = useState<LinkDialogState>(LINK_DIALOG_CLOSED);
  const [activeTagIds, setActiveTagIds] = useState<Set<number>>(new Set());

  // The filter bar shows only tags actually in use, so orphans never clutter it.
  const inUseTags = useMemo(() => {
    const byId = new Map<number, Tag>();
    for (const link of links ?? []) {
      for (const tag of link.tags) byId.set(tag.id, tag);
    }
    return [...byId.values()].sort((a, b) =>
      a.name.localeCompare(b.name, undefined, { sensitivity: "base" }),
    );
  }, [links]);

  const toggleTag = (id: number) =>
    setActiveTagIds((prev) => {
      const next = new Set(prev);
      next.has(id) ? next.delete(id) : next.add(id);
      return next;
    });

  // A link matches when it carries every selected tag (AND-narrowing).
  const visible = (links ?? []).filter((link) => {
    if (activeTagIds.size === 0) return true;
    const ids = new Set(link.tags.map((t) => t.id));
    return [...activeTagIds].every((id) => ids.has(id));
  });

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        {inUseTags.length > 0 ? (
          <div className="flex flex-wrap items-center gap-1">
            <button
              type="button"
              onClick={() => setActiveTagIds(new Set())}
              className={`rounded-full border px-2 py-0.5 text-xs ${
                activeTagIds.size === 0 ? "bg-secondary font-medium" : "text-muted-foreground"
              }`}
            >
              All
            </button>
            {inUseTags.map((tag) => {
              const on = activeTagIds.has(tag.id);
              return (
                <button
                  key={tag.id}
                  type="button"
                  onClick={() => toggleTag(tag.id)}
                  className="rounded-full border px-2 py-0.5 text-xs font-medium"
                  style={
                    on
                      ? { background: paletteColor(tag.color), color: paletteInk(tag.color), borderColor: "transparent" }
                      : undefined
                  }
                >
                  {tag.name}
                </button>
              );
            })}
          </div>
        ) : (
          <span />
        )}
        <Button size="sm" className="shrink-0" onClick={() => setDialog({ open: true, link: null })}>
          <Plus className="size-4" />
          Add link
        </Button>
      </div>

      <div className="min-h-0 flex-1 divide-y overflow-auto">
        {visible.map((link) => (
          <LinkRow key={link.id} link={link} onEdit={() => setDialog({ open: true, link })} />
        ))}
        {(links ?? []).length === 0 && (
          <p className="py-6 text-center text-sm text-muted-foreground">
            No links yet — add one above.
          </p>
        )}
        {(links ?? []).length > 0 && visible.length === 0 && (
          <p className="py-6 text-center text-sm text-muted-foreground">
            No links match these tags.
          </p>
        )}
      </div>

      <LinkDialog dialog={dialog} onClose={() => setDialog(LINK_DIALOG_CLOSED)} />
    </div>
  );
}

function LinkRow({ link, onEdit }: { link: Link; onEdit: () => void }) {
  const deleteLink = useDeleteLink();
  const [confirming, setConfirming] = useState(false);
  const host = hostOf(link.url);

  return (
    <div className="group flex items-start gap-2 py-2 first:pt-0">
      <ExternalLink className="mt-0.5 size-4 shrink-0 text-muted-foreground" />
      <div className="min-w-0 flex-1">
        <div className="flex items-baseline gap-1.5">
          <a
            href={link.url}
            target="_blank"
            rel="noopener noreferrer"
            className="truncate font-medium hover:underline"
          >
            {link.name}
          </a>
          {host && <span className="shrink-0 text-xs text-muted-foreground">{host}</span>}
        </div>
        {link.description && (
          <p className="text-sm text-muted-foreground">{link.description}</p>
        )}
        {link.tags.length > 0 && (
          <div className="mt-1 flex flex-wrap gap-1">
            {link.tags.map((tag) => (
              <span
                key={tag.id}
                className="rounded-[4px] px-1.5 py-px text-[11px] font-medium"
                style={{ background: paletteColor(tag.color), color: paletteInk(tag.color) }}
              >
                {tag.name}
              </span>
            ))}
          </div>
        )}
      </div>
      <div
        className={`flex shrink-0 items-center gap-0.5 transition-opacity focus-within:opacity-100 group-hover:opacity-100 ${
          confirming ? "opacity-100" : "opacity-0"
        }`}
      >
        {confirming ? (
          <>
            <Button
              variant="destructive"
              size="sm"
              className="h-6 px-2 text-xs"
              onClick={() => deleteLink.mutate(link.id)}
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
            <Button variant="ghost" size="icon-sm" aria-label="Edit link" onClick={onEdit}>
              <Pencil className="size-3.5" />
            </Button>
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label="Delete link"
              onClick={() => setConfirming(true)}
            >
              <Trash2 className="size-3.5" />
            </Button>
          </>
        )}
      </div>
    </div>
  );
}
