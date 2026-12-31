SET foreign_key_checks = 0;

INSERT INTO organizations (id, name, student_number_digits)
VALUES (1, '외대 축구부', 9);

INSERT INTO members (id, organization_id, email, password, is_administrator, last_login)
VALUES (1, 1, 'john.doe@example.com', 'password123', TRUE, '2024-07-01 10:00:00');

INSERT INTO units (id, name, organization_id)
VALUES (1, '사회과학대학', 1);

-- 팀4는 삭제된 팀
INSERT INTO teams (id, unit_id, name, logo_image_url, team_color, is_deleted)
VALUES (1, 1, '팀1', 'http://example.com/logo_1.png', '#FF0000', 0),
       (2, 1, '팀2', 'http://example.com/logo_2.png', '#0000FF', 0),
       (3, 1, '팀3', 'http://example.com/logo_3.png', '#00FF00', 0),
       (4, 1, '팀4', 'http://example.com/logo_4.png', '#FFFF00', 1),
       (5, 1, '팀5', 'http://example.com/logo_5.png', '#00FFFF', 0);

INSERT INTO players (id, name, student_number)
VALUES (1, '선수1', '202100001'),
       (2, '선수2', '202100002'),
       (3, '선수3', '202100003'),
       (4, '선수4', '202100004'),
       (5, '선수5', '202100005'),
       (6, '선수6', '202100006'),
       (7, '선수7', '202100007');

-- 대회1, 2는 축구, 대회3은 농구
INSERT INTO leagues (id, organization_id, administrator_id, name, start_at, end_at, is_deleted, max_round, in_progress_round, sport_type)
VALUES (1, 1, 1, '축구 대회1', '2023-11-01 00:00:00', '2023-11-30 23:59:59', FALSE, '결승', '4강', 'SOCCER'),
       (2, 1, 1, '축구 대회2', '2023-11-01 00:00:00', '2023-11-30 23:59:59', FALSE, '결승', '4강', 'SOCCER'),
       (3, 1, 1, '농구 대회', '2023-11-01 00:00:00', '2023-11-30 23:59:59', FALSE, '결승', '4강', 'BASKETBALL');

-- 경기1~4: 대회1 종료, 경기5: 대회1 진행 중, 경기6: 대회2 종료, 경기7: 대회3 종료
INSERT INTO games (id, administrator_id, league_id, name, start_time, video_id, quarter_changed_at, game_quarter, state, round, is_pk_taken)
VALUES (1, 1, 1, '경기1', '2023-11-12 10:00:00', null, '2023-11-12 11:35:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (2, 1, 1, '경기2', '2023-11-12 12:00:00', null, '2023-11-12 13:35:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (3, 1, 1, '경기3', '2023-11-12 14:00:00', null, '2023-11-12 15:35:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (4, 1, 1, '경기4', '2023-11-12 16:00:00', null, '2023-11-12 17:35:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (5, 1, 1, '경기5 진행 중', '2023-11-12 18:00:00', null, '2023-11-12 18:45:00', 'SECOND_HALF', 'PLAYING', '4강', FALSE),
       (6, 1, 2, '경기6', '2023-11-13 10:00:00', null, '2023-11-13 11:35:00', 'POST_GAME', 'FINISHED', '4강', FALSE),
       (7, 1, 3, '경기7', '2023-11-14 10:00:00', null, '2023-11-14 11:35:00', 'POST_GAME', 'FINISHED', '4강', FALSE);

INSERT INTO game_teams (id, game_id, team_id, cheer_count, score, pk_score, result)
VALUES (1, 1, 1, 0, 0, 0, null),
       (2, 1, 3, 0, 0, 0, null),
       (3, 2, 2, 0, 0, 0, null),
       (4, 2, 1, 0, 0, 0, null),
       (5, 3, 4, 0, 0, 0, null),
       (6, 3, 3, 0, 0, 0, null),
       (7, 4, 2, 0, 0, 0, null),
       (8, 4, 3, 0, 0, 0, null),
       (9, 5, 1, 0, 0, 0, null),
       (10, 5, 2, 0, 0, 0, null),
       (11, 6, 3, 0, 0, 0, null),
       (12, 6, 5, 0, 0, 0, null),
       (13, 7, 1, 0, 0, 0, null),
       (14, 7, 2, 0, 0, 0, null);

INSERT INTO lineup_players (id, game_team_id, player_id, jersey_number, is_captain, state, is_playing, replaced_player_id)
VALUES (1, 2, 1, 1, FALSE, 'STARTER', TRUE, null),   -- 선수1: 팀3(경기1)
       (2, 4, 1, 1, FALSE, 'STARTER', TRUE, null),   -- 선수1: 팀1(경기2)
       (3, 7, 1, 1, FALSE, 'STARTER', TRUE, null),   -- 선수1: 팀2(경기4)
       (4, 1, 2, 2, FALSE, 'STARTER', TRUE, null),   -- 선수2: 팀1(경기1)
       (5, 6, 2, 2, FALSE, 'STARTER', TRUE, null),   -- 선수2: 팀3(경기3)
       (6, 5, 3, 3, FALSE, 'STARTER', TRUE, null),   -- 선수3: 삭제된 팀4(경기3)
       (7, 3, 3, 3, FALSE, 'STARTER', TRUE, null),   -- 선수3: 팀2(경기2)
       (8, 9, 4, 4, FALSE, 'STARTER', TRUE, null),   -- 선수4: 팀1(진행 중인 경기5)
       (9, 4, 5, 5, FALSE, 'STARTER', TRUE, null),   -- 선수5: 팀1(경기2)
       (10, 8, 6, 6, FALSE, 'STARTER', TRUE, null),  -- 선수6: 팀3(경기4, 대회1)
       (11, 12, 6, 6, FALSE, 'STARTER', TRUE, null), -- 선수6: 팀5(경기6, 대회2)
       (12, 13, 7, 7, FALSE, 'STARTER', TRUE, null), -- 선수7: 팀1(경기7, 대회3)
       (13, 14, 7, 7, FALSE, 'STARTER', TRUE, null); -- 선수7: 팀2(경기7, 대회3)

-- 타임라인 id 는 입력 순서대로 커진다. 같은 선수의 "마지막 득점"은 id 가 큰 쪽이다
INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2)
VALUES
    -- 선수2: 팀3에서 2골 (먼저), 팀1에서 1골 (나중). 개수가 많은 팀3이 뽑혀야 한다
    ('SCORE', 3, 'SECOND_HALF', 10, 5, 1, 5, 0, 6, 0),
    ('SCORE', 3, 'SECOND_HALF', 20, 5, 1, 5, 0, 6, 0),
    -- 선수3: 삭제된 팀4에서 2골 (경기3), 팀2에서 1골 (경기2)
    ('SCORE', 3, 'SECOND_HALF', 30, 6, 1, 5, 0, 6, 0),
    ('SCORE', 3, 'SECOND_HALF', 40, 6, 1, 5, 0, 6, 0),
    -- 선수1: 팀3(경기1) 1골 -> 팀1(경기2) 1골 -> 팀2(경기4) 1골, 모두 같은 득점. 마지막인 팀2가 뽑혀야 한다
    ('SCORE', 1, 'SECOND_HALF', 10, 1, 1, 1, 0, 2, 0),
    ('SCORE', 1, 'SECOND_HALF', 20, 4, 1, 1, 0, 2, 0),
    ('SCORE', 2, 'SECOND_HALF', 10, 7, 1, 3, 0, 4, 0),
    ('SCORE', 2, 'SECOND_HALF', 20, 2, 1, 3, 0, 4, 0),
    -- 선수5: 팀1에서 2골. 저장 행에는 이미 팀2가 들어 있다
    ('SCORE', 2, 'SECOND_HALF', 30, 9, 1, 3, 0, 4, 0),
    ('SCORE', 2, 'SECOND_HALF', 40, 9, 1, 3, 0, 4, 0),
    -- 선수6: 대회1에서 팀3 1골
    ('SCORE', 4, 'SECOND_HALF', 10, 10, 1, 7, 0, 8, 0),
    -- 선수1: 팀2(경기4) 1골 (마지막 득점)
    ('SCORE', 4, 'SECOND_HALF', 20, 3, 1, 7, 0, 8, 0),
    -- 선수4: 진행 중인 경기5에서만 득점
    ('SCORE', 5, 'SECOND_HALF', 10, 8, 1, 9, 0, 10, 0),
    -- 선수6: 대회2에서 팀5 3골 (대회1의 팀3 선택에 섞이면 안 된다)
    ('SCORE', 6, 'SECOND_HALF', 10, 11, 1, 11, 0, 12, 0),
    ('SCORE', 6, 'SECOND_HALF', 20, 11, 1, 11, 0, 12, 0),
    ('SCORE', 6, 'SECOND_HALF', 30, 11, 1, 11, 0, 12, 0),
    -- 선수7(농구): 팀1에서 2점 + 3점 = 5점(2회), 팀2에서 1점 자유투 3회 = 3점(3회). 점수 합이 큰 팀1이 뽑혀야 한다
    ('SCORE', 7, 'FOURTH_QUARTER', 10, 12, 2, 13, 0, 14, 0),
    ('SCORE', 7, 'FOURTH_QUARTER', 20, 12, 3, 13, 0, 14, 0),
    ('SCORE', 7, 'FOURTH_QUARTER', 30, 13, 1, 13, 0, 14, 0),
    ('SCORE', 7, 'FOURTH_QUARTER', 40, 13, 1, 13, 0, 14, 0),
    ('SCORE', 7, 'FOURTH_QUARTER', 50, 13, 1, 13, 0, 14, 0);

-- V26 이전에 저장된 행을 흉내낸다: team_id 가 비어 있다. 선수5 행만 재집계와 다른 팀2 가 이미 들어 있다
INSERT INTO league_top_scorers (id, league_id, player_id, ranking, goal_count, team_id)
VALUES (1, 1, 1, 1, 3, NULL),
       (2, 1, 2, 2, 3, NULL),
       (3, 1, 3, 2, 3, NULL),
       (4, 1, 4, 5, 1, NULL),
       (5, 1, 5, 4, 2, 2),
       (6, 1, 6, 5, 1, NULL),
       (7, 2, 6, 1, 3, NULL),
       (8, 3, 7, 1, 8, NULL);

SET foreign_key_checks = 1;
