DELETE FROM presence;
DELETE FROM rehearsal;
DELETE from user_auth;
DELETE FROM roles;

-- INSERT ROLES
INSERT INTO roles(name) VALUES ('ROLE_ADMIN');
INSERT INTO roles(name) VALUES ('ROLE_USER');
INSERT INTO roles(name) VALUES ('ROLE_FINANCE');
INSERT INTO roles(name) VALUES ('ROLE_ROLL_CALL');

-- INSERT USERS
insert into user_auth(id, admin_level, created_at, email, instrument, is_active, is_associated, name, password, situation, updated_at)
VALUES (1, 0, CURRENT_DATE, 'gabrosa', 1, true, false, 'Gabriel', '1234', 1, CURRENT_DATE);
insert into user_auth(id, admin_level, created_at, email, instrument, is_active, is_associated, name, password, situation, updated_at)
VALUES (2, 0, CURRENT_DATE, 'biavilalta', 1, true, false, 'Beatriz', '1234', 1, CURRENT_DATE);
insert into user_auth(id, admin_level, created_at, email, instrument, is_active, is_associated, name, password, situation, updated_at)
VALUES (3, 0, CURRENT_DATE, 'GABIAROLALTA', 1, true, false, 'Gabia', '1234', 1, CURRENT_DATE);
insert into user_auth(id, admin_level, created_at, email, instrument, is_active, is_associated, name, password, situation, updated_at)
VALUES (4, 0, CURRENT_DATE, 'laisegabrielle', 1, true, false, 'Lalau', '1234', 1, CURRENT_DATE);

-- Explicit ids above do not advance H2 2.x identity columns
ALTER TABLE user_auth ALTER COLUMN id RESTART WITH 100;

-- INSERT REHEARSALS
insert into rehearsal(id, date) values (1, '2022-10-02');
insert into rehearsal(id, date) values (2, '2022-11-02');
insert into rehearsal(id, date) values (3, '2022-12-02');

-- INSERT PRESENCES
-- present
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (0, 1, 1);
-- present
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (0, 1, 2);
--absent
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (1, 1, 3);
--absent
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (1, 1, 4);

--observation
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (2, 2, 1);
--present
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (0, 2, 2);
--observation
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (2, 2, 3);
--absent
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (1, 2, 4);

--absent
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (1, 3, 1);
--observation
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (2, 3, 2);
--present
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (0, 3, 3);
--present
INSERT INTO presence(type, rehearsal_id, user_auth_id) VALUES (0, 3, 4);

