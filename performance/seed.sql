INSERT INTO users (email, password_hash, full_name, role)
SELECT 'b2-perf-' || n || '@example.invalid', demo.password_hash, 'B2 synthetic student ' || n, 'STUDENT'
FROM generate_series(1, 10000) n CROSS JOIN users demo
WHERE demo.email = 'student1@example.com'
ON CONFLICT (email) DO NOTHING;

INSERT INTO events (organizer_id, title, capacity, status, registration_opens_at,
                    registration_closes_at, cancellation_deadline, starts_at, ends_at)
SELECT organizer.id, 'B2 performance event ' || n, 5000, 'PUBLISHED',
       now() - interval '1 hour', now() + interval '1 day', now() + interval '1 day',
       now() + interval '2 days', now() + interval '2 days 1 hour'
FROM generate_series(1, 1000) n CROSS JOIN users organizer
WHERE organizer.email = 'organizer1@example.com'
AND NOT EXISTS (SELECT 1 FROM events e WHERE e.title = 'B2 performance event ' || n);

DO $$
BEGIN
    IF (SELECT count(*) FROM users WHERE email LIKE 'b2-perf-%@example.invalid') <> 10000
       OR (SELECT count(*) FROM events WHERE title LIKE 'B2 performance event %') <> 1000 THEN
        RAISE EXCEPTION 'Expected exactly 10000 synthetic users and 1000 synthetic events';
    END IF;
END $$;
