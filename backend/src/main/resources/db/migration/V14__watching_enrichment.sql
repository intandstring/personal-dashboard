-- Two additions to watch_item, both fed from TMDB metadata we already fetch:
--
--  * tmdb_rating: the community score (vote_average, 0.0–10.0), stored so a card
--    can show "★ 8.1" without a round trip. Distinct from the user's own rating.
--  * season_episode_counts: a season_number -> episode_count map, e.g.
--    {"1": 8, "2": 10}. The /tv/{id} call that already gives us the season count
--    also returns this per-season breakdown; keeping it lets the widget render
--    "E5 of 10" and roll a "+1 episode" into the next season with no extra call.
--
-- This is the schema's first JSONB column; a season->count map is small, atomic
-- and never queried by key, so a child table would be heavier for no gain.
-- tmdb_rating is DOUBLE PRECISION (not NUMERIC): it maps to the entity's Double
-- and keeps TMDB's raw vote_average without rounding to one decimal.
ALTER TABLE watch_item
    ADD COLUMN tmdb_rating           DOUBLE PRECISION,
    ADD COLUMN season_episode_counts JSONB;
