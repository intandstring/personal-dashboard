import { useState } from "react";
import { useCreateLink, useDeleteLink, useUpdateLink } from "@/api/links";
import type { Link } from "@/api/types/links";
import { TagInput } from "@/components/TagInput";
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
import { Textarea } from "@/components/ui/textarea";

export interface LinkDialogState {
  open: boolean;
  link: Link | null;
}

export const LINK_DIALOG_CLOSED: LinkDialogState = { open: false, link: null };

export function LinkDialog({
  dialog,
  onClose,
}: {
  dialog: LinkDialogState;
  onClose: () => void;
}) {
  const createLink = useCreateLink();
  const updateLink = useUpdateLink();
  const deleteLink = useDeleteLink();

  const editing = dialog.link;
  const [name, setName] = useState("");
  const [url, setUrl] = useState("");
  const [description, setDescription] = useState("");
  const [tags, setTags] = useState<string[]>([]);
  const [lastKey, setLastKey] = useState("");

  // Closing clears the seed key, so reopening — even to add another link —
  // always re-seeds instead of keeping the last one's typed-in values.
  if (!dialog.open && lastKey !== "") setLastKey("");
  const key = `${dialog.open}-${editing?.id ?? "new"}`;
  if (dialog.open && key !== lastKey) {
    setLastKey(key);
    setName(editing?.name ?? "");
    setUrl(editing?.url ?? "");
    setDescription(editing?.description ?? "");
    setTags((editing?.tags ?? []).map((t) => t.name));
  }

  const save = () => {
    const request = {
      name: name.trim(),
      url: url.trim(),
      description: description.trim() || null,
      tags,
    };
    const action = editing
      ? updateLink.mutateAsync({ id: editing.id, request })
      : createLink.mutateAsync(request);
    action.then(onClose);
  };

  const remove = () => {
    if (editing) deleteLink.mutateAsync(editing.id).then(onClose);
  };

  return (
    <Dialog open={dialog.open} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{editing ? "Edit link" : "New link"}</DialogTitle>
        </DialogHeader>
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="link-name">Name</Label>
            <Input
              id="link-name"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Base UI docs"
              maxLength={100}
              autoFocus
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="link-url">Link</Label>
            <Input
              id="link-url"
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              placeholder="example.com"
              maxLength={2048}
            />
          </div>
          <div className="grid gap-2">
            <Label htmlFor="link-description">
              Description<span className="font-normal text-muted-foreground"> — optional</span>
            </Label>
            <Textarea
              id="link-description"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="What is it?"
              maxLength={300}
              className="min-h-16 resize-none"
            />
          </div>
          <div className="grid gap-2">
            <Label>Tags</Label>
            <TagInput value={tags} onChange={setTags} />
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
          <Button onClick={save} disabled={!name.trim() || !url.trim()}>
            Save
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
