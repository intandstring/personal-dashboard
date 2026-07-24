-- Which statuses have a start date at all, as a lookup rule rather than a
-- hardcoded check — the same way end_date_label decides who has an end date.
-- A backlog game hasn't been started, so its "Started" field is meaningless:
-- the dialog hides it and the service rejects one, both reading this column.
ALTER TABLE game_status
    ADD COLUMN tracks_started BOOLEAN NOT NULL DEFAULT true;

UPDATE game_status SET tracks_started = false WHERE code = 'BACKLOG';
