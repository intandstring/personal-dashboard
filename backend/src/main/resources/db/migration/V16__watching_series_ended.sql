-- Whether a series has finished airing, from TMDB's own `status` field.
--
-- This exists to make "+1 episode" safe to auto-finish on. TMDB's season count
-- reflects what has *aired*, so reaching the last known episode does not mean
-- the show is over: Severance reports three seasons and "Returning Series".
-- Auto-setting such a row to Finished would bury a show still in progress, so
-- the status only flips when the series is genuinely done.
--
-- Stored as a boolean rather than TMDB's status string: "Ended" and "Canceled"
-- both mean the same thing to us, and normalising upstream vocabulary at the
-- boundary is what the module already does for media_type.
ALTER TABLE watch_item
    ADD COLUMN series_ended BOOLEAN;
