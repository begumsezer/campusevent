-- Synthetic group membership for the reserved-capacity demo (CR-1 / BR-9).
-- Kept apart from R__seed_dev_data.sql so that adding it does not re-run the event and registration seed.
UPDATE users SET student_group = 'CS_CLUB'
WHERE email IN ('student5@example.com', 'student6@example.com')
  AND student_group IS NULL;
