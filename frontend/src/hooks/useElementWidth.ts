import { useCallback, useEffect, useRef, useState } from "react";

/**
 * Tracks an element's width via ResizeObserver.
 *
 * react-grid-layout's own useContainerWidth freezes at its first measurement,
 * which leaves the grid sized for the initial window: on a wide monitor the
 * last column lands well short of the right edge and widgets can't be dragged
 * into the remaining space.
 *
 * The returned `ref` is a callback ref so measuring starts whenever the node
 * attaches — the dashboard renders a loading state before the grid container
 * exists, so an effect-based ref would miss it.
 */
export function useElementWidth<T extends HTMLElement>() {
  const [width, setWidth] = useState(0);
  const node = useRef<T | null>(null);
  const observer = useRef<ResizeObserver | null>(null);

  const measure = useCallback(() => {
    if (node.current) setWidth(node.current.getBoundingClientRect().width);
  }, []);

  const ref = useCallback(
    (next: T | null) => {
      observer.current?.disconnect();
      node.current = next;
      if (!next) return;
      measure();
      observer.current = new ResizeObserver(measure);
      observer.current.observe(next);
    },
    [measure],
  );

  // Belt and braces: the window listener covers maximising onto a second
  // monitor even where ResizeObserver delivery is unreliable.
  useEffect(() => {
    window.addEventListener("resize", measure);
    return () => {
      window.removeEventListener("resize", measure);
      observer.current?.disconnect();
    };
  }, [measure]);

  return { ref, width };
}
