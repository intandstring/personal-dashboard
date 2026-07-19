export function HelloWidget() {
  return (
    <div className="flex h-full flex-col items-center justify-center gap-1 text-center">
      <p className="text-lg font-medium">Hello, dashboard!</p>
      <p className="text-sm text-muted-foreground">
        Drag me by the title bar, resize from the corner.
      </p>
    </div>
  );
}
