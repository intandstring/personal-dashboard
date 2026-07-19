-- Optional per-workout amount (steps, km, m, ...); the unit is implied by the
-- workout type and only known to the frontend.
ALTER TABLE workout
    ADD COLUMN amount double precision CHECK (amount IS NULL OR amount > 0);
