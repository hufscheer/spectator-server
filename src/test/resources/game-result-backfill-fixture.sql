SET foreign_key_checks = 0;

INSERT INTO organizations (id, name, student_number_digits)
VALUES (1, '외대', 9);

INSERT INTO members (id, organization_id, email, password, is_administrator, last_login)
VALUES (1, 1, 'john.doe@example.com', 'password123', TRUE, '2024-07-01 10:00:00');

INSERT INTO units (id, name, organization_id)
VALUES (1, '사회과학대학', 1);

INSERT INTO teams (id, unit_id, name, logo_image_url, team_color, is_deleted)
VALUES (1, 1, '팀1', 'http://example.com/logo_1.png', '#FF0000', 0),
       (2, 1, '팀2', 'http://example.com/logo_2.png', '#0000FF', 0);

INSERT INTO leagues (id, organization_id, administrator_id, name, start_at, end_at, is_deleted, max_round, in_progress_round, sport_type)
VALUES (1, 1, 1, '축구 대회', '2024-03-01 00:00:00', '2024-03-31 23:59:59', FALSE, '결승', '4강', 'SOCCER'),
       (2, 1, 1, '삭제된 대회', '2024-03-01 00:00:00', '2024-03-31 23:59:59', TRUE, '결승', '4강', 'SOCCER');

INSERT INTO games (id, administrator_id, league_id, name, start_time, video_id, quarter_changed_at, game_quarter, state, round, is_pk_taken)
VALUES (1, 1, 1, '정규 승', '2024-03-28 10:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE),
       (2, 1, 1, '정규 패(뒤 팀 승)', '2024-03-28 11:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE),
       (3, 1, 1, '무승부', '2024-03-28 12:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE),
       (4, 1, 1, '승부차기 승', '2024-03-28 13:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', TRUE),
       (5, 1, 1, '승부차기 동점', '2024-03-28 14:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', TRUE),
       (6, 1, 1, '승부차기 안 했는데 pk_score 다름', '2024-03-28 15:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE),
       (7, 1, 1, '팀 하나뿐', '2024-03-28 16:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE),
       (8, 1, 1, '진행 중', '2024-03-28 17:00:00', null, null, 'SECOND_HALF', 'PLAYING', '4강', FALSE),
       (9, 1, 1, '이미 결과 있음', '2024-03-28 18:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE),
       (10, 1, 2, '삭제된 대회 경기', '2024-03-28 19:00:00', null, null, 'POST_GAME', 'FINISHED', '4강', FALSE);

-- 경기9 는 점수(0:3)와 다른 결과가 이미 들어 있다. 채워진 값은 건드리지 않는다
INSERT INTO game_teams (id, game_id, team_id, cheer_count, score, pk_score, result)
VALUES (1, 1, 1, 0, 2, 0, null),
       (2, 1, 2, 0, 1, 0, null),
       (3, 2, 1, 0, 0, 0, null),
       (4, 2, 2, 0, 3, 0, null),
       (5, 3, 1, 0, 1, 0, null),
       (6, 3, 2, 0, 1, 0, null),
       (7, 4, 1, 0, 1, 3, null),
       (8, 4, 2, 0, 1, 4, null),
       (9, 5, 1, 0, 2, 3, null),
       (10, 5, 2, 0, 2, 3, null),
       (11, 6, 1, 0, 1, 5, null),
       (12, 6, 2, 0, 1, 4, null),
       (13, 7, 1, 0, 3, 0, null),
       (14, 8, 1, 0, 2, 0, null),
       (15, 8, 2, 0, 0, 0, null),
       (16, 9, 1, 0, 0, 0, 'WIN'),
       (17, 9, 2, 0, 3, 0, 'LOSE'),
       (18, 10, 1, 0, 4, 0, null),
       (19, 10, 2, 0, 1, 0, null);

SET foreign_key_checks = 1;
