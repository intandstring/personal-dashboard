-- A game's end date means different things depending on how it ended, and most
-- statuses have no end date at all. Which statuses carry one — and what to call
-- it — is data, not code: NULL end_date_label means "no end date for this
-- status", and the UI uses the label for the field it shows.
ALTER TABLE game_status ADD COLUMN end_date_label VARCHAR(32);

UPDATE game_status SET end_date_label = 'Finished' WHERE code = 'FINISHED';
UPDATE game_status SET end_date_label = 'Dropped'  WHERE code = 'DROPPED';

-- finished_at now holds a finish date or a drop date, so the old name lies.
ALTER TABLE game RENAME COLUMN finished_at TO ended_at;

-- Backfill: an end date only belongs on a status that has one.
UPDATE game SET ended_at = NULL
WHERE ended_at IS NOT NULL
  AND status NOT IN (SELECT code FROM game_status WHERE end_date_label IS NOT NULL);
