-- Metadata IGDB already returns for a game, kept so a library row can show more
-- than a title and platform:
--
--  * igdb_rating: the aggregated critic score (0–100). On its own scale, not
--    normalised to the user's 1–10 rating — the two answer different questions.
--  * developer: the first company IGDB credits as a developer.
--  * hours_to_beat: IGDB's "normally to beat" time, in whole hours, fetched from
--    its separate time-to-beat endpoint only for the game the user picks.
-- igdb_rating is DOUBLE PRECISION (not NUMERIC) to map to the entity's Double
-- and keep IGDB's raw aggregated_rating without rounding.
ALTER TABLE game
    ADD COLUMN igdb_rating   DOUBLE PRECISION,
    ADD COLUMN developer     VARCHAR(200),
    ADD COLUMN hours_to_beat INT;
