CREATE TABLE workout (
    id               BIGSERIAL PRIMARY KEY,
    date             DATE         NOT NULL,
    type             VARCHAR(32)  NOT NULL,
    duration_minutes INT          NOT NULL,
    notes            TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_workout_date ON workout (date);
