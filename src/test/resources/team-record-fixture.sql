SET foreign_key_checks = 0;

INSERT INTO organizations (id, name, student_number_digits)
VALUES (1, '외대', 9);

INSERT INTO members (id, organization_id, email, password, is_administrator, last_login)
VALUES (1, 1, 'john.doe@example.com', 'password123', TRUE, '2024-07-01 10:00:00');

INSERT INTO units (id, name, organization_id)
VALUES (1, '사회과학대학', 1);

-- 팀C 는 삭제된 팀이다(지난 경기의 상대 팀으로만 남는다). 팀F 는 경기가 없다
INSERT INTO teams (id, unit_id, name, logo_image_url, team_color, sport_type, is_deleted)
VALUES (1, 1, '팀A', 'http://example.com/a.png', '#FF0000', 'SOCCER', FALSE),
       (2, 1, '팀B', 'http://example.com/b.png', '#0000FF', 'SOCCER', FALSE),
       (3, 1, '팀C', 'http://example.com/c.png', '#00FF00', 'SOCCER', TRUE),
       (4, 1, '팀D', 'http://example.com/d.png', '#111111', 'BASKETBALL', FALSE),
       (5, 1, '팀E', 'http://example.com/e.png', '#222222', 'BASKETBALL', FALSE),
       (6, 1, '팀F', 'http://example.com/f.png', '#333333', 'SOCCER', FALSE);

INSERT INTO players (id, name, student_number)
VALUES (1, '김철수', '202100001'),
       (2, '가나다', '202100002'),
       (3, '박영희', '202100003'),
       (4, '이민수', '202100004'),
       (5, '나현', '202100005'),
       (6, '김민준', '202100006'),
       (7, '최농구', '202100007');

-- 박영희는 지금 팀B 소속이지만 예전에 팀A 로 뛰었다
INSERT INTO team_players (id, team_id, player_id, jersey_number)
VALUES (1, 1, 1, 10),
       (2, 1, 2, 7),
       (3, 1, 5, null),
       (4, 1, 6, 3),
       (5, 2, 3, 9),
       (6, 2, 4, 4),
       (7, 4, 7, 23);

INSERT INTO leagues (id, organization_id, administrator_id, name, start_at, end_at, is_deleted, max_round, in_progress_round, sport_type)
VALUES (1, 1, 1, '축구 리그1', '2023-10-01 00:00:00', '2023-11-30 23:59:59', FALSE, '결승', '4강', 'SOCCER'),
       (2, 1, 1, '축구 리그2', '2023-10-01 00:00:00', '2023-11-30 23:59:59', FALSE, '결승', '4강', 'SOCCER'),
       (3, 1, 1, '삭제된 리그', '2023-10-01 00:00:00', '2023-11-30 23:59:59', TRUE, '결승', '4강', 'SOCCER'),
       (4, 1, 1, '농구 리그', '2023-10-01 00:00:00', '2023-11-30 23:59:59', FALSE, '결승', '4강', 'BASKETBALL');

-- 경기5와 경기6은 시작 시각이 같다(경기 id 가 큰 쪽이 최신)
INSERT INTO games (id, administrator_id, league_id, name, start_time, video_id, quarter_changed_at, game_quarter, state, round, is_pk_taken)
VALUES (1, 1, 1, '경기1 A vs B', '2023-11-01 10:00:00', null, '2023-11-01 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (2, 1, 1, '경기2 A vs C', '2023-11-02 10:00:00', null, '2023-11-02 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (3, 1, 2, '경기3 A vs B', '2023-11-03 10:00:00', null, '2023-11-03 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (4, 1, 2, '경기4 A vs B 승부차기', '2023-11-04 10:00:00', null, '2023-11-04 12:00:00', 'POST_GAME', 'FINISHED', '4강', TRUE),
       (5, 1, 2, '경기5 A vs C', '2023-11-05 10:00:00', null, '2023-11-05 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (6, 1, 2, '경기6 A vs B', '2023-11-05 10:00:00', null, '2023-11-05 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (7, 1, 2, '경기7 A vs B 진행 중', '2023-11-07 10:00:00', null, '2023-11-07 10:45:00', 'SECOND_HALF', 'PLAYING', '4강', FALSE),
       (8, 1, 2, '경기8 A vs B 예정', '2023-11-08 10:00:00', null, null, 'PRE_GAME', 'SCHEDULED', '4강', FALSE),
       (9, 1, 3, '경기9 삭제된 리그', '2023-11-09 10:00:00', null, '2023-11-09 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (10, 1, 2, '경기10 상대 없음', '2023-10-31 10:00:00', null, '2023-10-31 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (11, 1, 4, '경기11 D vs E', '2023-11-01 10:00:00', null, '2023-11-01 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (12, 1, 4, '경기12 D vs E', '2023-11-02 10:00:00', null, '2023-11-02 12:00:00', 'POST_GAME', 'FINISHED', '4강', FALSE);

INSERT INTO game_teams (id, game_id, team_id, cheer_count, score, pk_score, result)
VALUES (1, 1, 1, 0, 2, 0, 'WIN'),
       (2, 1, 2, 0, 1, 0, 'LOSE'),
       (3, 2, 1, 0, 1, 0, 'DRAW'),
       (4, 2, 3, 0, 1, 0, 'DRAW'),
       (5, 3, 1, 0, 0, 0, 'LOSE'),
       (6, 3, 2, 0, 2, 0, 'WIN'),
       (7, 4, 1, 0, 1, 4, 'WIN'),
       (8, 4, 2, 0, 1, 3, 'LOSE'),
       (9, 5, 1, 0, 3, 0, 'WIN'),
       (10, 5, 3, 0, 0, 0, 'LOSE'),
       (11, 6, 1, 0, 2, 0, 'DRAW'),
       (12, 6, 2, 0, 2, 0, 'DRAW'),
       (13, 7, 1, 0, 5, 0, null),
       (14, 7, 2, 0, 0, 0, null),
       (15, 8, 1, 0, 0, 0, null),
       (16, 8, 2, 0, 0, 0, null),
       (17, 9, 1, 0, 9, 0, 'WIN'),
       (18, 9, 2, 0, 0, 0, 'LOSE'),
       (19, 10, 1, 0, 0, 0, null),
       (20, 11, 4, 0, 80, 0, 'WIN'),
       (21, 11, 5, 0, 70, 0, 'LOSE'),
       (22, 12, 4, 0, 60, 0, 'LOSE'),
       (23, 12, 5, 0, 65, 0, 'WIN');

INSERT INTO lineup_players (id, game_team_id, player_id, jersey_number, is_captain, state, is_playing, replaced_player_id)
VALUES (1, 1, 1, 10, TRUE, 'STARTER', TRUE, null),   -- 경기1 팀A 김철수
       (2, 1, 3, 9, FALSE, 'STARTER', TRUE, null),   -- 경기1 팀A 박영희
       (3, 2, 4, 4, TRUE, 'STARTER', TRUE, null),    -- 경기1 팀B 이민수
       (4, 3, 1, 10, TRUE, 'STARTER', TRUE, null),   -- 경기2 팀A 김철수
       (5, 5, 1, 10, TRUE, 'STARTER', TRUE, null),   -- 경기3 팀A 김철수
       (6, 6, 3, 9, TRUE, 'STARTER', TRUE, null),    -- 경기3 팀B 박영희
       (7, 7, 2, 7, TRUE, 'STARTER', TRUE, null),    -- 경기4 팀A 가나다
       (8, 7, 3, 9, FALSE, 'STARTER', TRUE, null),   -- 경기4 팀A 박영희
       (9, 7, 1, 10, FALSE, 'STARTER', TRUE, null),  -- 경기4 팀A 김철수
       (10, 9, 3, 9, TRUE, 'STARTER', TRUE, null),   -- 경기5 팀A 박영희
       (11, 9, 2, 7, FALSE, 'STARTER', TRUE, null),  -- 경기5 팀A 가나다
       (12, 9, 1, 10, FALSE, 'STARTER', TRUE, null), -- 경기5 팀A 김철수
       (13, 11, 2, 7, TRUE, 'STARTER', TRUE, null),  -- 경기6 팀A 가나다
       (14, 11, 3, 9, FALSE, 'STARTER', TRUE, null), -- 경기6 팀A 박영희
       (15, 12, 4, 4, TRUE, 'STARTER', TRUE, null),  -- 경기6 팀B 이민수
       (16, 13, 1, 10, TRUE, 'STARTER', TRUE, null), -- 경기7 팀A 김철수
       (17, 13, 6, 3, FALSE, 'STARTER', TRUE, null), -- 경기7 팀A 김민준
       (18, 17, 1, 10, TRUE, 'STARTER', TRUE, null), -- 경기9 팀A 김철수
       (19, 20, 7, 23, TRUE, 'STARTER', TRUE, null); -- 경기11 팀D 최농구

-- 종료된 경기의 득점(팀A 기준 김철수 2, 박영희 3, 가나다 3 / 도움 박영희 3, 김철수 1)
INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, assist_lineup_player_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2)
VALUES ('SCORE', 1, 'FIRST_HALF', 10, 1, null, 1, 1, 1, 2, 0),
       ('SCORE', 1, 'FIRST_HALF', 20, 2, null, 1, 1, 2, 2, 0),
       ('SCORE', 1, 'SECOND_HALF', 60, 3, null, 1, 1, 2, 2, 1),
       ('SCORE', 2, 'FIRST_HALF', 10, 4, null, 1, 3, 1, 4, 0),
       ('SCORE', 3, 'FIRST_HALF', 10, 6, null, 1, 5, 0, 6, 1),
       ('SCORE', 4, 'FIRST_HALF', 10, 7, 8, 1, 7, 1, 8, 0),
       ('SCORE', 5, 'FIRST_HALF', 10, 10, 12, 1, 9, 1, 10, 0),
       ('SCORE', 5, 'FIRST_HALF', 20, 10, null, 1, 9, 2, 10, 0),
       ('SCORE', 5, 'SECOND_HALF', 60, 11, 10, 1, 9, 3, 10, 0),
       ('SCORE', 6, 'FIRST_HALF', 10, 13, 14, 1, 11, 1, 12, 0),
       ('SCORE', 6, 'SECOND_HALF', 60, 15, null, 1, 11, 1, 12, 1);

-- 개인 득점에서 빠지는 기록: 김철수의 자책골(경기3), 김철수의 승부차기 성공(경기4), 이민수의 자책골(경기6)
INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2)
VALUES ('OWN_GOAL', 3, 'SECOND_HALF', 70, 5, 1, 5, 0, 6, 2),
       ('OWN_GOAL', 6, 'SECOND_HALF', 80, 15, 1, 11, 2, 12, 1);
INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, is_success)
VALUES ('PK', 4, 'PENALTY_SHOOTOUT', 10, 9, TRUE);

-- 세지 않는 경기의 득점: 진행 중인 경기7(김철수 3골, 김민준 도움 3), 삭제된 대회의 경기9(김철수 2골)
INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, assist_lineup_player_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2)
VALUES ('SCORE', 7, 'FIRST_HALF', 10, 16, 17, 1, 13, 1, 14, 0),
       ('SCORE', 7, 'FIRST_HALF', 20, 16, 17, 1, 13, 2, 14, 0),
       ('SCORE', 7, 'FIRST_HALF', 30, 16, 17, 1, 13, 3, 14, 0),
       ('SCORE', 9, 'FIRST_HALF', 10, 18, null, 1, 17, 1, 18, 0),
       ('SCORE', 9, 'FIRST_HALF', 20, 18, null, 1, 17, 2, 18, 0);

-- 농구: 최농구 3점슛 1개와 2점슛 1개
INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, assist_lineup_player_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2)
VALUES ('SCORE', 11, 'FIRST_QUARTER', 5, 19, null, 3, 20, 3, 21, 0),
       ('SCORE', 11, 'FIRST_QUARTER', 6, 19, null, 2, 20, 5, 21, 0);

SET foreign_key_checks = 1;
