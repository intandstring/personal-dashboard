-- Multi-day events. Only all-day events may span days: a clock time across
-- several days is ambiguous, so a timed event stays single-day. end_date is
-- the last day the event covers (inclusive), null for a single-day event.
ALTER TABLE planner_event
    ADD COLUMN end_date DATE,
    ADD CONSTRAINT planner_event_span_all_day_only
        CHECK (end_date IS NULL OR (start_time IS NULL AND end_date >= date));
