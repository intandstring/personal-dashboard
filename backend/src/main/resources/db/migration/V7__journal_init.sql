CREATE TABLE journal_entry (
    id         BIGSERIAL PRIMARY KEY,
    body       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ
);

-- The widget only ever reads newest-first.
CREATE INDEX idx_journal_entry_created_at ON journal_entry (created_at DESC);
