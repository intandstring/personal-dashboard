import { useMemo, useState } from "react";
import { X } from "lucide-react";
import { useTags } from "@/api/links";
import { paletteColor, paletteInk } from "@/lib/palette";
import { Input } from "@/components/ui/input";

interface TagInputProps {
  value: string[];
  onChange: (tags: string[]) => void;
}

/**
 * Freeform tag entry: type a name and press Enter or comma to add a chip; a new
 * name becomes a tag on save, an existing one is reused. Suggestions come from
 * the tags already in use. Colors mirror the saved palette slot (neutral until
 * a brand-new tag is saved).
 */
export function TagInput({ value, onChange }: TagInputProps) {
  const { data: tags } = useTags();
  const [input, setInput] = useState("");

  // Known tag name (lower-case) -> palette slot, so chips echo their saved color.
  const colorByName = useMemo(
    () => new Map((tags ?? []).map((t) => [t.name.toLowerCase(), t.color])),
    [tags],
  );

  const has = (name: string) => value.some((v) => v.toLowerCase() === name.toLowerCase());

  const add = (raw: string) => {
    const name = raw.trim();
    if (name && !has(name)) onChange([...value, name]);
    setInput("");
  };

  const remove = (name: string) => onChange(value.filter((v) => v !== name));

  const onKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === "Enter" || e.key === ",") {
      e.preventDefault();
      add(input);
    } else if (e.key === "Backspace" && input === "" && value.length > 0) {
      remove(value[value.length - 1]);
    }
  };

  const suggestions = (tags ?? [])
    .filter((t) => t.name.toLowerCase().includes(input.trim().toLowerCase()) && !has(t.name))
    .slice(0, 6);

  return (
    <div className="grid gap-1.5">
      {value.length > 0 && (
        <div className="flex flex-wrap gap-1">
          {value.map((name) => {
            const slot = colorByName.get(name.toLowerCase());
            return (
              <span
                key={name}
                className="inline-flex items-center gap-1 rounded-[4px] px-1.5 py-0.5 text-xs font-medium"
                style={{ background: paletteColor(slot), color: paletteInk(slot) }}
              >
                {name}
                <button
                  type="button"
                  onClick={() => remove(name)}
                  aria-label={`Remove ${name} tag`}
                  className="opacity-70 hover:opacity-100"
                >
                  <X className="size-3" />
                </button>
              </span>
            );
          })}
        </div>
      )}
      <div className="relative">
        <Input
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={onKeyDown}
          onBlur={() => add(input)}
          placeholder="Add a tag…"
          maxLength={50}
        />
        {input.trim() !== "" && suggestions.length > 0 && (
          <div className="absolute top-full left-0 z-10 mt-1 w-full overflow-hidden rounded-md border bg-popover p-1 shadow-md">
            {suggestions.map((t) => (
              <button
                key={t.id}
                type="button"
                // Commit before blur fires, so clicking a suggestion adds it.
                onMouseDown={(e) => {
                  e.preventDefault();
                  add(t.name);
                }}
                className="flex w-full items-center gap-2 rounded-sm px-2 py-1 text-left text-sm hover:bg-accent"
              >
                <span
                  className="size-2.5 rounded-full"
                  style={{ background: paletteColor(t.color) }}
                  aria-hidden
                />
                {t.name}
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
