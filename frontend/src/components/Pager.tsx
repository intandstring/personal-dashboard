import { ChevronLeft, ChevronRight } from "lucide-react";
import { Button } from "@/components/ui/button";

/**
 * Numbered pager for the discovery feeds. Deliberately module-agnostic — both
 * Discover and Playing Next use it — and deliberately dumb: it renders the page
 * count it is given and reports clicks, so the caller owns what a page costs.
 *
 * Renders nothing for a single page, so a short feed doesn't grow a control
 * that can't do anything.
 */
export function Pager({
  page,
  totalPages,
  onChange,
  disabled = false,
}: {
  page: number;
  totalPages: number;
  onChange: (page: number) => void;
  disabled?: boolean;
}) {
  if (totalPages <= 1) return null;

  const pages = Array.from({ length: totalPages }, (_, i) => i + 1);

  return (
    <nav className="flex items-center justify-center gap-1" aria-label="Pages">
      <Button
        type="button"
        size="icon-sm"
        variant="ghost"
        className="size-6"
        aria-label="Previous page"
        disabled={disabled || page <= 1}
        onClick={() => onChange(page - 1)}
      >
        <ChevronLeft className="size-3.5" />
      </Button>

      {pages.map((n) => (
        <Button
          key={n}
          type="button"
          size="sm"
          variant={n === page ? "default" : "ghost"}
          className="h-6 min-w-6 px-1.5 text-[11px]"
          aria-label={`Page ${n}`}
          aria-current={n === page ? "page" : undefined}
          disabled={disabled}
          onClick={() => onChange(n)}
        >
          {n}
        </Button>
      ))}

      <Button
        type="button"
        size="icon-sm"
        variant="ghost"
        className="size-6"
        aria-label="Next page"
        disabled={disabled || page >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        <ChevronRight className="size-3.5" />
      </Button>
    </nav>
  );
}
