-- Fixture for repository tests (see Task 3 of the Lambda + Neon migration plan).
-- Davi (id 4) has no presences. Rehearsal 14 is the day after the 2026-03-31 range end.

INSERT INTO user_auth (id, admin_level, created_at, email, instrument, is_active, is_associated, name, password, situation, updated_at) VALUES
    (1, 0, '2026-01-01 10:00:00', 'ana@example.com',   4, true,  true, 'Ana',   'x', 0, NULL),
    (2, 0, '2026-01-01 10:00:00', 'bruno@example.com', 3, true,  true, 'Bruno', 'x', 0, NULL),
    (3, 0, '2026-01-01 10:00:00', 'carla@example.com', 0, false, true, 'Carla', 'x', 0, NULL),
    (4, 0, '2026-01-01 10:00:00', 'davi@example.com',  2, true,  true, 'Davi',  'x', 0, NULL);

INSERT INTO rehearsal (id, date) VALUES
    (10, '2026-01-10'),
    (11, '2026-02-14'),
    (12, '2026-03-31'),
    (13, '2026-05-01'),
    (14, '2026-04-01');

-- type: 0 = PRESENT, 1 = ABSENT, 2 = OBSERVATION
INSERT INTO presence (id, rehearsal_id, user_auth_id, type) VALUES
    (100, 10, 1, 0),
    (101, 10, 2, 1),
    (102, 10, 3, 2),
    (103, 11, 1, 0),
    (104, 11, 2, 0),
    (105, 12, 1, 1),
    (106, 12, 2, 0),
    (107, 13, 1, 0),
    (108, 14, 2, 0);

INSERT INTO payments (id, created_at, date, observation, payment_value, updated_at, user_auth_id, payment_date) VALUES
    (200, '2026-01-15 12:00:00.123456', '2026-01-01T00:00:00.000', 'Janeiro', 20.0, NULL, 1, '2026-01-15');
