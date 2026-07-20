CREATE TABLE planner_category (
    code       VARCHAR(32) PRIMARY KEY,
    label      VARCHAR(64) NOT NULL,
    -- Named palette slot (resolved to hex per theme in the frontend). Unlike
    -- budget, every planner category is colored — the calendar chip is the color.
    color      VARCHAR(16) NOT NULL,
    sort_order INT         NOT NULL DEFAULT 0,
    is_default BOOLEAN     NOT NULL DEFAULT false
);

INSERT INTO planner_category (code, label, color, sort_order, is_default) VALUES
    ('PERSONAL', 'Personal', 'blue',    1, true),
    ('WORK',     'Work',     'orange',  2, false),
    ('HEALTH',   'Health',   'green',   3, false),
    ('SOCIAL',   'Social',   'magenta', 4, false),
    ('ERRANDS',  'Errands',  'aqua',    5, false);

-- Single-day events: a date, optionally a start time, optionally an end time
-- (an end without a start makes no sense, hence the combined check).
CREATE TABLE planner_event (
    id         BIGSERIAL PRIMARY KEY,
    title      VARCHAR(120) NOT NULL,
    category   VARCHAR(32)  NOT NULL REFERENCES planner_category (code),
    date       DATE         NOT NULL,
    start_time TIME,
    end_time   TIME,
    notes      VARCHAR(500),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CHECK (end_time IS NULL OR (start_time IS NOT NULL AND end_time > start_time))
);

-- Both widgets read date ranges (a month, or just today).
CREATE INDEX idx_planner_event_date ON planner_event (date);
