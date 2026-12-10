ALTER TABLE audit_entries
    ADD COLUMN IF NOT EXISTS action_type VARCHAR(64) NOT NULL DEFAULT 'STATE_CHANGE';

CREATE INDEX IF NOT EXISTS idx_audit_timestamp
    ON audit_entries (timestamp DESC, id DESC);