-- Metadata pulled from IGDB, so a game can be added without typing everything.
ALTER TABLE game
    ADD COLUMN igdb_id       INT,
    -- IGDB image id rather than a URL: the frontend builds
    -- images.igdb.com/igdb/image/upload/t_<size>/<id>.jpg, so the table
    -- thumbnail and the dialog can request different sizes of one image.
    ADD COLUMN igdb_cover_id VARCHAR(64),
    -- The game's release date, which is not started_at (when *you* started it).
    ADD COLUMN released_at   DATE;

-- Partial: hand-typed games keep a NULL igdb_id and never collide.
CREATE UNIQUE INDEX idx_game_igdb ON game (igdb_id) WHERE igdb_id IS NOT NULL;

-- Which IGDB platform a lookup row corresponds to is data, not code, so a
-- search result can pre-select a platform without a Java change per console.
-- NULL means "never auto-selected" — the user picks.
ALTER TABLE game_platform ADD COLUMN igdb_slug VARCHAR(64);

UPDATE game_platform SET igdb_slug = 'win'          WHERE code = 'PC';
UPDATE game_platform SET igdb_slug = 'ps5'          WHERE code = 'PS5';
UPDATE game_platform SET igdb_slug = 'series-x-s'   WHERE code = 'XBOX';
UPDATE game_platform SET igdb_slug = 'switch-2'     WHERE code = 'SWITCH_2';
UPDATE game_platform SET igdb_slug = 'meta-quest-3' WHERE code = 'QUEST_3';
