-- Panes: dynamic user-created pages that group widgets. Each dashboard_layout
-- row (one per widget) gains a pane_id, so a widget lives on exactly one pane.
CREATE TABLE dashboard_pane (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(64) NOT NULL,
    sort_order INT         NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Seed one pane so existing widgets have a home after the backfill below.
INSERT INTO dashboard_pane (name, sort_order) VALUES ('Dashboard', 0);

-- Add the grouping column nullable, backfill every existing widget onto the
-- seeded pane (preserving the current single-grid arrangement), then lock it
-- NOT NULL. ON DELETE CASCADE makes deleting a pane drop its widget rows, which
-- is exactly "return those widgets to the Add-widget pool".
ALTER TABLE dashboard_layout
    ADD COLUMN pane_id BIGINT REFERENCES dashboard_pane (id) ON DELETE CASCADE;
UPDATE dashboard_layout
    SET pane_id = (SELECT id FROM dashboard_pane ORDER BY id LIMIT 1);
ALTER TABLE dashboard_layout ALTER COLUMN pane_id SET NOT NULL;
CREATE INDEX idx_dashboard_layout_pane_id ON dashboard_layout (pane_id);
