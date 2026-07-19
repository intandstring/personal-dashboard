-- No default: a game's platform is optional and starts unset.
CREATE TABLE game_platform (
    code       VARCHAR(32) PRIMARY KEY,
    label      VARCHAR(64) NOT NULL,
    icon       VARCHAR(64) NOT NULL,
    sort_order INT         NOT NULL,
    is_default BOOLEAN     NOT NULL DEFAULT false
);

INSERT INTO game_platform (code, label, icon, sort_order) VALUES
    ('SWITCH_2', 'Switch 2', 'gamepad-directional', 1),
    ('PC',       'PC',       'monitor',             2),
    ('PS5',      'PS5',      'gamepad-2',           3),
    ('XBOX',     'Xbox',     'gamepad',             4),
    ('QUEST_3',  'Quest 3',  'glasses',             5);

-- Statuses drive app behaviour (the Now Playing widget filters on PLAYING), so
-- unlike platforms these rows are not safe to remove without a code change.
CREATE TABLE game_status (
    code       VARCHAR(16) PRIMARY KEY,
    label      VARCHAR(64) NOT NULL,
    sort_order INT         NOT NULL,
    -- Pre-selected when adding a game; independent of display order.
    is_default BOOLEAN     NOT NULL DEFAULT false
);

INSERT INTO game_status (code, label, sort_order, is_default) VALUES
    ('PLAYING',  'Playing',  1, false),
    ('FINISHED', 'Finished', 2, false),
    ('BACKLOG',  'Backlog',  3, true),
    ('DROPPED',  'Dropped',  4, false);

CREATE TABLE game (
    id           BIGSERIAL PRIMARY KEY,
    title        VARCHAR(200)     NOT NULL,
    platform     VARCHAR(32) REFERENCES game_platform (code),
    status       VARCHAR(16)      NOT NULL REFERENCES game_status (code),
    rating       INT CHECK (rating BETWEEN 1 AND 10),
    hours_played DOUBLE PRECISION NOT NULL DEFAULT 0,
    started_at   DATE,
    finished_at  DATE,
    notes        TEXT
);

CREATE INDEX idx_game_status ON game (status);
CREATE INDEX idx_game_platform ON game (platform);
