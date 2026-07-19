CREATE TABLE game (
    id           BIGSERIAL PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    platform     VARCHAR(64),
    status       VARCHAR(16)  NOT NULL,
    rating       INT CHECK (rating BETWEEN 1 AND 10),
    hours_played DOUBLE PRECISION NOT NULL DEFAULT 0,
    started_at   DATE,
    finished_at  DATE,
    notes        TEXT
);

CREATE INDEX idx_game_status ON game (status);
