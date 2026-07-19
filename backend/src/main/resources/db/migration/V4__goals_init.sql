-- Statuses drive app behaviour (the Goals widget lists ACTIVE goals), so these
-- rows are not safe to remove without a code change.
CREATE TABLE goal_status (
    code       VARCHAR(16) PRIMARY KEY,
    label      VARCHAR(64) NOT NULL,
    sort_order INT         NOT NULL,
    -- Pre-selected when adding a goal; independent of display order.
    is_default BOOLEAN     NOT NULL DEFAULT false
);

INSERT INTO goal_status (code, label, sort_order, is_default) VALUES
    ('ACTIVE',    'Active',    1, true),
    ('COMPLETED', 'Completed', 2, false),
    ('ARCHIVED',  'Archived',  3, false);

CREATE TABLE goal (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(200)     NOT NULL,
    description   TEXT,
    target_value  DOUBLE PRECISION NOT NULL,
    current_value DOUBLE PRECISION NOT NULL DEFAULT 0,
    unit          VARCHAR(32),
    deadline      DATE,
    status        VARCHAR(16)      NOT NULL DEFAULT 'ACTIVE' REFERENCES goal_status (code)
);

CREATE TABLE goal_progress (
    id        BIGSERIAL PRIMARY KEY,
    goal_id   BIGINT           NOT NULL REFERENCES goal (id) ON DELETE CASCADE,
    value     DOUBLE PRECISION NOT NULL,
    logged_at TIMESTAMPTZ      NOT NULL DEFAULT now(),
    note      TEXT
);

CREATE INDEX idx_goal_progress_goal_id ON goal_progress (goal_id);
