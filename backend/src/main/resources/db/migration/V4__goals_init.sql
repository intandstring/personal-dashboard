CREATE TABLE goal (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(200)     NOT NULL,
    description   TEXT,
    target_value  DOUBLE PRECISION NOT NULL,
    current_value DOUBLE PRECISION NOT NULL DEFAULT 0,
    unit          VARCHAR(32),
    deadline      DATE,
    status        VARCHAR(16)      NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE goal_progress (
    id        BIGSERIAL PRIMARY KEY,
    goal_id   BIGINT           NOT NULL REFERENCES goal (id) ON DELETE CASCADE,
    value     DOUBLE PRECISION NOT NULL,
    logged_at TIMESTAMPTZ      NOT NULL DEFAULT now(),
    note      TEXT
);

CREATE INDEX idx_goal_progress_goal_id ON goal_progress (goal_id);
