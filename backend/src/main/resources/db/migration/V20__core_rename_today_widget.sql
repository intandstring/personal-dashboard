-- The "Today" widget became "Schedule": it lists the whole calendar with a
-- category filter, not just today. widget_key is the registry key persisted per
-- placement, so the rename has to carry the existing row across or the widget
-- silently loses its spot on the pane and returns to the Add-widget pool.
UPDATE dashboard_layout SET widget_key = 'schedule' WHERE widget_key = 'today';
