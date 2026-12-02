-- DEV ONLY: the mock data has placeholder hashes that are not valid BCrypt, so nobody can log in.
-- This gives every placeholder row one known password: Password123!
-- Rows with a real hash are untouched, so running it twice is safe.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

UPDATE expense_management.employee
SET password_hash = crypt('Password123!', gen_salt('bf', 10))
WHERE password_hash LIKE '$2a$10$DEVPLACEHOLDER%';