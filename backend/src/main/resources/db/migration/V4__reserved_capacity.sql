-- CR-1 / BR-9: Sentetik öğrenci grup bilgisi ve etkinlik rezerve kontenjan alanları
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS student_group VARCHAR(100);

ALTER TABLE events
    ADD COLUMN IF NOT EXISTS reserved_group VARCHAR(100),
    ADD COLUMN IF NOT EXISTS reserved_capacity INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS reservation_release_at TIMESTAMPTZ;

ALTER TABLE events
    ADD CONSTRAINT ck_events_reserved_capacity
    CHECK (reserved_capacity >= 0 AND reserved_capacity <= capacity);