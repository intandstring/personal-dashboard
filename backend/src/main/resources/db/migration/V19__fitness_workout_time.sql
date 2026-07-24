-- Optional time of day the workout was done. Nullable: plenty of entries are
-- logged after the fact without a precise time, and the calendar treats a
-- workout with no time the same as before.
ALTER TABLE workout
    ADD COLUMN start_time TIME;
