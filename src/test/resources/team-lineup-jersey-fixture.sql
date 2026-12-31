SET foreign_key_checks = 0;

-- team-fixture.sql 위에 얹는다. 선수 3(이현제)은 팀 1에서 9번, 팀 3에서 30번이다
INSERT INTO team_players (id, team_id, player_id, jersey_number)
VALUES (6, 3, 3, 30);

INSERT INTO leagues (id, administrator_id, organization_id, name, start_at, end_at, max_round, in_progress_round,
                     is_deleted)
VALUES (1, 1, 1, '등번호 대회', '2026-11-01 00:00:00', '2026-12-31 00:00:00', '4강', '4강', false);

INSERT INTO games (id, administrator_id, league_id, name, start_time, video_id, quarter_changed_at,
                   game_quarter, state, round, is_pk_taken)
VALUES (1, 1, 1, '예정 경기', '2026-12-10T10:00:00', null, '2026-12-10T10:00:00', 'PRE_GAME', 'SCHEDULED', '4강', false),
       (2, 1, 1, '진행 경기', '2026-12-01T10:00:00', null, '2026-12-01T10:00:00', 'FIRST_HALF', 'PLAYING', '4강', false),
       (3, 1, 1, '끝난 경기', '2026-11-20T10:00:00', null, '2026-11-20T12:00:00', 'POST_GAME', 'FINISHED', '4강', false),
       (4, 1, 1, '다른 팀 예정 경기', '2026-12-11T10:00:00', null, '2026-12-11T10:00:00', 'PRE_GAME', 'SCHEDULED', '4강', false);

INSERT INTO game_teams (id, game_id, team_id, cheer_count, score, pk_score)
VALUES (1, 1, 1, 0, 0, 0), (2, 1, 2, 0, 0, 0),
       (3, 2, 1, 0, 0, 0), (4, 2, 2, 0, 0, 0),
       (5, 3, 1, 0, 0, 0), (6, 3, 2, 0, 0, 0),
       (7, 4, 3, 0, 0, 0), (8, 4, 2, 0, 0, 0);

INSERT INTO lineup_players (id, game_team_id, player_id, jersey_number, is_captain, state, is_playing)
VALUES (1, 1, 3, 9, false, 'STARTER', true),
       (2, 1, 4, 11, false, 'STARTER', true),
       (3, 3, 3, 9, false, 'STARTER', true),
       (4, 5, 3, 9, false, 'STARTER', true),
       (5, 7, 3, 30, false, 'STARTER', true);

SET foreign_key_checks = 1;
