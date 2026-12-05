CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL
                  CHECK (role IN ('STUDENT', 'ORGANIZER', 'ADMIN')),
    active        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE events (
    id                      BIGSERIAL PRIMARY KEY,
    organizer_id            BIGINT       NOT NULL REFERENCES users(id),
    title                   VARCHAR(255) NOT NULL,
    description             VARCHAR(2000),
    capacity                INTEGER      NOT NULL,
    status                  VARCHAR(30)  NOT NULL
                            CHECK (status IN ('DRAFT', 'PUBLISHED', 'REGISTRATION_CLOSED',
                                              'COMPLETED', 'CANCELLED')),
    registration_opens_at   TIMESTAMPTZ  NOT NULL,
    registration_closes_at  TIMESTAMPTZ  NOT NULL,
    cancellation_deadline   TIMESTAMPTZ  NOT NULL,
    starts_at               TIMESTAMPTZ  NOT NULL,
    ends_at                 TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_events_capacity CHECK (capacity BETWEEN 1 AND 5000),
    CONSTRAINT ck_events_dates CHECK (
        registration_opens_at < registration_closes_at
        AND registration_closes_at <= starts_at
        AND starts_at < ends_at
    )
);

CREATE INDEX idx_events_organizer ON events (organizer_id);

CREATE TABLE registrations (
    id                BIGSERIAL PRIMARY KEY,
    event_id          BIGINT      NOT NULL REFERENCES events(id),
    student_id        BIGINT      NOT NULL REFERENCES users(id),
    status            VARCHAR(20) NOT NULL
                      CHECK (status IN ('CONFIRMED', 'WAITLISTED', 'CANCELLED',
                                        'ATTENDED', 'NO_SHOW')),
    joined_at         TIMESTAMPTZ NOT NULL,
    waitlist_position INTEGER,
    CONSTRAINT ck_registrations_waitlist CHECK (
        waitlist_position IS NULL
        OR (status = 'WAITLISTED' AND waitlist_position >= 1)
    )
);

-- BR-1: bir öğrenci bir etkinlikte aynı anda tek aktif kayda sahip olabilir.
-- Kısmi index: iptal edilmiş kayıt yeniden kayıt olmayı engellemez.
CREATE UNIQUE INDEX uq_registration_active
    ON registrations (event_id, student_id)
    WHERE status <> 'CANCELLED';

-- Bekleme listesi sırası (BR-4): joined_at, eşitlikte id
CREATE INDEX idx_registrations_queue
    ON registrations (event_id, status, joined_at, id);

CREATE INDEX idx_registrations_student ON registrations (student_id);

CREATE TABLE notifications (
    id           BIGSERIAL PRIMARY KEY,
    recipient_id BIGINT       NOT NULL REFERENCES users(id),
    type         VARCHAR(255) NOT NULL,
    message      VARCHAR(1000) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    read         BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_notifications_recipient ON notifications (recipient_id);

CREATE TABLE audit_entries (
    id          BIGSERIAL PRIMARY KEY,
    actor_id    BIGINT       REFERENCES users(id),
    entity_type VARCHAR(255) NOT NULL,
    entity_id   BIGINT       NOT NULL,
    old_state   VARCHAR(255),
    new_state   VARCHAR(255),
    timestamp   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_entity ON audit_entries (entity_type, entity_id);