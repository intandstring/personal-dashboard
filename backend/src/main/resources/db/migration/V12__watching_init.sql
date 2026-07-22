-- Watch statuses mirror game_status, including end_date_label: NULL means the
-- status carries no end date, otherwise the label names it in the UI.
CREATE TABLE watch_status (
    code           VARCHAR(16) PRIMARY KEY,
    label          VARCHAR(64) NOT NULL,
    sort_order     INT         NOT NULL,
    -- Pre-selected when adding an item; independent of display order.
    is_default     BOOLEAN     NOT NULL DEFAULT false,
    end_date_label VARCHAR(32)
);

INSERT INTO watch_status (code, label, sort_order, is_default, end_date_label) VALUES
    ('WATCHING',  'Watching',  1, false, NULL),
    ('FINISHED',  'Finished',  2, false, 'Finished'),
    ('WATCHLIST', 'Watchlist', 3, true,  NULL),
    ('DROPPED',   'Dropped',   4, false, 'Dropped');

CREATE TABLE watch_item (
    id            BIGSERIAL    PRIMARY KEY,
    title         VARCHAR(300) NOT NULL,
    media_type    VARCHAR(8)   NOT NULL CHECK (media_type IN ('MOVIE', 'TV')),
    status        VARCHAR(16)  NOT NULL REFERENCES watch_status (code),
    -- TMDB identity; NULL for entries typed in by hand.
    tmdb_id       INT,
    -- TMDB's relative image path (e.g. /abc.jpg), not a URL: the frontend
    -- builds the CDN link so the list and the dialog can ask for two sizes.
    poster_path   VARCHAR(200),
    release_year  INT,
    overview      TEXT,
    rating        INT CHECK (rating BETWEEN 1 AND 10),
    season        INT CHECK (season  >= 0),
    episode       INT CHECK (episode >= 0),
    total_seasons INT,
    started_at    DATE,
    -- Finish date or drop date depending on status; see end_date_label.
    ended_at      DATE,
    notes         TEXT,
    -- Episode progress is meaningless on a film. The dialog hides the fields
    -- and the service rejects them; this is the last line of defence.
    CONSTRAINT watch_item_progress_tv_only
        CHECK (media_type = 'TV' OR (season IS NULL AND episode IS NULL))
);

-- Stops the same title being added twice from search. Partial, so any number of
-- hand-typed rows (tmdb_id NULL) can coexist. Scoped by media_type because a
-- film and a series can share a TMDB id.
CREATE UNIQUE INDEX idx_watch_item_tmdb ON watch_item (media_type, tmdb_id)
    WHERE tmdb_id IS NOT NULL;
CREATE INDEX idx_watch_item_status ON watch_item (status);
