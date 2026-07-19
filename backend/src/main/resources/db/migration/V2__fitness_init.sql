-- Allowed workout types. The database is the source of truth: add a row here
-- (or in a later migration) and it appears in the UI without a code change.
CREATE TABLE workout_type (
    code        VARCHAR(32) PRIMARY KEY,
    label       VARCHAR(64) NOT NULL,
    icon        VARCHAR(64) NOT NULL,
    -- Unit for the workout's optional amount; NULL means this type logs
    -- duration only.
    amount_unit VARCHAR(16),
    sort_order  INT         NOT NULL,
    -- Pre-selected when logging a workout; independent of display order.
    is_default  BOOLEAN     NOT NULL DEFAULT false
);

INSERT INTO workout_type (code, label, icon, amount_unit, sort_order, is_default) VALUES
    ('run',   'Run',   'footprints',      'km',    1, true),
    ('walk',  'Walk',  'person-standing', 'steps', 2, false),
    ('lift',  'Lift',  'dumbbell',        NULL,    3, false),
    ('bike',  'Bike',  'bike',            'km',    4, false),
    ('swim',  'Swim',  'waves',           'm',     5, false),
    ('yoga',  'Yoga',  'flower-2',        NULL,    6, false),
    ('climb', 'Climb', 'mountain',        NULL,    7, false),
    ('other', 'Other', 'activity',        NULL,    8, false);

CREATE TABLE workout (
    id               BIGSERIAL PRIMARY KEY,
    date             DATE             NOT NULL,
    type             VARCHAR(32)      NOT NULL REFERENCES workout_type (code),
    duration_minutes INT              NOT NULL,
    -- Optional count whose unit depends on the type (steps, km, m, ...).
    amount           DOUBLE PRECISION CHECK (amount IS NULL OR amount > 0),
    notes            TEXT,
    created_at       TIMESTAMPTZ      NOT NULL DEFAULT now()
);

CREATE INDEX idx_workout_date ON workout (date);
CREATE INDEX idx_workout_type ON workout (type);
