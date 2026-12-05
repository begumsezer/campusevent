-- Development seed data (SYNTHETIC ONLY - no real people, no real credentials).
-- Loaded only with the "dev" Spring profile (see application-dev.properties).
-- Repeatable migration: safe to re-run, existing rows are never duplicated.
--
-- Every seeded account uses the same throwaway development password:
--     Password123!
-- (stored below as a BCrypt hash, strength 10)

-- ---------------------------------------------------------------- users
INSERT INTO users (email, password_hash, full_name, role, active) VALUES
    ('admin@example.com',       '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Alex Admin',       'ADMIN',     TRUE),
    ('organizer1@example.com',  '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Olive Organizer',  'ORGANIZER', TRUE),
    ('organizer2@example.com',  '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Owen Organizer',   'ORGANIZER', TRUE),
    ('student1@example.com',    '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Sam Student',      'STUDENT',   TRUE),
    ('student2@example.com',    '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Sky Student',      'STUDENT',   TRUE),
    ('student3@example.com',    '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Sage Student',     'STUDENT',   TRUE),
    ('student4@example.com',    '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Stevie Student',   'STUDENT',   TRUE),
    ('student5@example.com',    '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Sasha Student',    'STUDENT',   TRUE),
    ('student6@example.com',    '$2a$10$RZYD1oU6PPKj013jpMJmF.prqi1jvjbKGeaEGfiD5.FlaTz6YiprC', 'Shay Student',     'STUDENT',   TRUE)
ON CONFLICT (email) DO NOTHING;

-- --------------------------------------------------------------- events
-- Dates are relative to "now" so the data stays valid whenever the seed runs.

-- Small capacity (2) so the waiting list can be demonstrated: 2 confirmed + 2 waitlisted.
INSERT INTO events (organizer_id, title, description, capacity, status,
                    registration_opens_at, registration_closes_at, cancellation_deadline,
                    starts_at, ends_at)
SELECT u.id, 'Intro to Robotics Workshop',
       'Hands-on beginner workshop. Very limited seats.',
       2, 'PUBLISHED',
       now() - interval '1 day', now() + interval '7 days', now() + interval '8 days',
       now() + interval '10 days', now() + interval '10 days 3 hours'
FROM users u
WHERE u.email = 'organizer1@example.com'
  AND NOT EXISTS (SELECT 1 FROM events e WHERE e.title = 'Intro to Robotics Workshop');

-- Large capacity, plenty of free seats.
INSERT INTO events (organizer_id, title, description, capacity, status,
                    registration_opens_at, registration_closes_at, cancellation_deadline,
                    starts_at, ends_at)
SELECT u.id, 'Career Day',
       'Meet industry speakers and ask questions.',
       100, 'PUBLISHED',
       now() - interval '2 days', now() + interval '14 days', now() + interval '15 days',
       now() + interval '16 days', now() + interval '16 days 6 hours'
FROM users u
WHERE u.email = 'organizer1@example.com'
  AND NOT EXISTS (SELECT 1 FROM events e WHERE e.title = 'Career Day');

-- Not yet open for registration.
INSERT INTO events (organizer_id, title, description, capacity, status,
                    registration_opens_at, registration_closes_at, cancellation_deadline,
                    starts_at, ends_at)
SELECT u.id, 'Open Source Hack Night',
       'Draft event, not visible to students yet.',
       30, 'DRAFT',
       now() + interval '5 days', now() + interval '20 days', now() + interval '21 days',
       now() + interval '22 days', now() + interval '22 days 4 hours'
FROM users u
WHERE u.email = 'organizer2@example.com'
  AND NOT EXISTS (SELECT 1 FROM events e WHERE e.title = 'Open Source Hack Night');

-- Registration window already closed.
INSERT INTO events (organizer_id, title, description, capacity, status,
                    registration_opens_at, registration_closes_at, cancellation_deadline,
                    starts_at, ends_at)
SELECT u.id, 'Data Science Seminar',
       'Registration is closed, event takes place soon.',
       50, 'REGISTRATION_CLOSED',
       now() - interval '10 days', now() - interval '1 hour', now() + interval '1 day',
       now() + interval '2 days', now() + interval '2 days 2 hours'
FROM users u
WHERE u.email = 'organizer2@example.com'
  AND NOT EXISTS (SELECT 1 FROM events e WHERE e.title = 'Data Science Seminar');

-- -------------------------------------------------------- registrations
-- Robotics Workshop (capacity 2): students 1-2 confirmed, 3-4 on the waiting list.
-- Waiting-list order follows joined_at (BR-4), positions are 1 and 2.
INSERT INTO registrations (event_id, student_id, status, joined_at, waitlist_position)
SELECT e.id, u.id, v.status, now() - v.joined_ago, v.pos
FROM (VALUES
    ('student1@example.com', 'CONFIRMED',  interval '5 hours', NULL::int),
    ('student2@example.com', 'CONFIRMED',  interval '4 hours', NULL::int),
    ('student3@example.com', 'WAITLISTED', interval '3 hours', 1),
    ('student4@example.com', 'WAITLISTED', interval '2 hours', 2)
) AS v(email, status, joined_ago, pos)
JOIN users  u ON u.email = v.email
JOIN events e ON e.title = 'Intro to Robotics Workshop'
WHERE NOT EXISTS (
    SELECT 1 FROM registrations r
    WHERE r.event_id = e.id AND r.student_id = u.id AND r.status <> 'CANCELLED'
);

-- Career Day: two confirmed registrations and one cancelled one
-- (shows that a cancelled student may register again, see uq_registration_active).
INSERT INTO registrations (event_id, student_id, status, joined_at, waitlist_position)
SELECT e.id, u.id, v.status, now() - v.joined_ago, NULL
FROM (VALUES
    ('student1@example.com', 'CONFIRMED', interval '30 hours'),
    ('student5@example.com', 'CONFIRMED', interval '20 hours')
) AS v(email, status, joined_ago)
JOIN users  u ON u.email = v.email
JOIN events e ON e.title = 'Career Day'
WHERE NOT EXISTS (
    SELECT 1 FROM registrations r
    WHERE r.event_id = e.id AND r.student_id = u.id AND r.status <> 'CANCELLED'
);

INSERT INTO registrations (event_id, student_id, status, joined_at, waitlist_position)
SELECT e.id, u.id, 'CANCELLED', now() - interval '40 hours', NULL
FROM users u
JOIN events e ON e.title = 'Career Day'
WHERE u.email = 'student6@example.com'
  AND NOT EXISTS (
    SELECT 1 FROM registrations r
    WHERE r.event_id = e.id AND r.student_id = u.id
);

-- Data Science Seminar: one confirmed registration.
INSERT INTO registrations (event_id, student_id, status, joined_at, waitlist_position)
SELECT e.id, u.id, 'CONFIRMED', now() - interval '3 days', NULL
FROM users u
JOIN events e ON e.title = 'Data Science Seminar'
WHERE u.email = 'student2@example.com'
  AND NOT EXISTS (
    SELECT 1 FROM registrations r
    WHERE r.event_id = e.id AND r.student_id = u.id AND r.status <> 'CANCELLED'
);

-- --------------------------------------------------------- notifications
INSERT INTO notifications (recipient_id, type, message, created_at, read)
SELECT u.id, 'REGISTRATION_CONFIRMED',
       'You are registered for Intro to Robotics Workshop.',
       now() - interval '5 hours', TRUE
FROM users u
WHERE u.email = 'student1@example.com'
  AND NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.recipient_id = u.id AND n.type = 'REGISTRATION_CONFIRMED'
      AND n.message = 'You are registered for Intro to Robotics Workshop.'
);

INSERT INTO notifications (recipient_id, type, message, created_at, read)
SELECT u.id, 'WAITLISTED',
       'You are on the waiting list for Intro to Robotics Workshop (position 1).',
       now() - interval '3 hours', FALSE
FROM users u
WHERE u.email = 'student3@example.com'
  AND NOT EXISTS (
    SELECT 1 FROM notifications n
    WHERE n.recipient_id = u.id AND n.type = 'WAITLISTED'
      AND n.message = 'You are on the waiting list for Intro to Robotics Workshop (position 1).'
);

-- ---------------------------------------------------------- audit entries
INSERT INTO audit_entries (actor_id, entity_type, entity_id, old_state, new_state, timestamp)
SELECT u.id, 'Event', e.id, 'DRAFT', 'PUBLISHED', now() - interval '1 day'
FROM events e
JOIN users u ON u.email = 'organizer1@example.com'
WHERE e.title = 'Intro to Robotics Workshop'
  AND NOT EXISTS (
    SELECT 1 FROM audit_entries a
    WHERE a.entity_type = 'Event' AND a.entity_id = e.id AND a.new_state = 'PUBLISHED'
);
