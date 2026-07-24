import { useEffect, useState } from "react";
import { Plus, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

/**
 * An optional date field.
 *
 * Unset, it shows an "Add …" button rather than a bare `<input type="date">`:
 * an empty native date input renders *today's* date in some browsers, which
 * reads as a value the user never chose. The input appears only once the user
 * opts in, with a clear (×) to unset it again — so an unset optional date is
 * genuinely blank everywhere. See the design-language note in CLAUDE.md.
 *
 * @param resetKey change it (e.g. the dialog's seed key) to collapse back to
 *                 the "Add" affordance when the dialog reopens for a new target
 */
export function OptionalDateField({
  id,
  label,
  value,
  onChange,
  min,
  resetKey,
  invalid,
}: {
  id: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  min?: string;
  resetKey?: string | number;
  invalid?: boolean;
}) {
  const [revealed, setRevealed] = useState(false);
  // A fresh dialog target collapses the field back to "Add"; a value that
  // survived the reseed (an event that has this date) keeps the input open.
  useEffect(() => setRevealed(false), [resetKey]);

  const show = revealed || value !== "";

  return (
    <div className="grid gap-2">
      <Label htmlFor={show ? id : undefined}>
        {label}
        <span className="font-normal text-muted-foreground"> — optional</span>
      </Label>
      {show ? (
        <div className="flex items-center gap-1.5">
          <Input
            id={id}
            type="date"
            value={value}
            min={min}
            aria-invalid={invalid || undefined}
            onChange={(e) => onChange(e.target.value)}
            className="min-w-0 flex-1"
          />
          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            aria-label={`Clear ${label.toLowerCase()}`}
            onClick={() => {
              onChange("");
              setRevealed(false);
            }}
          >
            <X className="size-3.5" />
          </Button>
        </div>
      ) : (
        <Button
          type="button"
          variant="outline"
          size="sm"
          className="justify-start font-normal text-muted-foreground"
          onClick={() => setRevealed(true)}
        >
          <Plus className="size-3.5" />
          Add {label.toLowerCase()}
        </Button>
      )}
    </div>
  );
}
