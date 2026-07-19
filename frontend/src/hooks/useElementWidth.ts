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
  const frame = useRef<number | null>(null);

  const measure = useCallback(() => {
    if (node.current) setWidth(node.current.getBoundingClientRect().width);
  }, []);

  /**
   * Keep re-measuring while the element reports zero width. Callers hide the
   * grid until it has a width, so latching on a pre-layout measurement of 0
   * would leave the dashboard permanently blank if no resize event follows.
   */
  const measureUntilNonZero = useCallback(() => {
    if (!node.current) return;
    const next = node.current.getBoundingClientRect().width;
    setWidth(next);
    if (next === 0) {
      frame.current = requestAnimationFrame(measureUntilNonZero);
    }
  }, []);

  const ref = useCallback(
    (next: T | null) => {
      observer.current?.disconnect();
      if (frame.current !== null) cancelAnimationFrame(frame.current);
      node.current = next;
      if (!next) return;
      measureUntilNonZero();
      observer.current = new ResizeObserver(measure);
      observer.current.observe(next);
    },
    [measure, measureUntilNonZero],
  );

  // Belt and braces: the window listener covers maximising onto a second
  // monitor even where ResizeObserver delivery is unreliable.
  useEffect(() => {
    window.addEventListener("resize", measure);
    return () => {
      window.removeEventListener("resize", measure);
      observer.current?.disconnect();
      if (frame.current !== null) cancelAnimationFrame(frame.current);
    };
  }, [measure]);

  return { ref, width };
}
