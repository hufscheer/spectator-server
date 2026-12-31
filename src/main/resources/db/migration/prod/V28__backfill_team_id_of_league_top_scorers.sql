-- V26 이전에 저장된 득점왕 행은 team_id 가 비어 있고, 그 대회 경기가 다시 끝나야 채워진다.
-- 재집계(PlayerInfoProvider.getLeagueScorerTeamIds)와 같은 규칙으로 비어 있는 행만 채운다:
-- 그 대회의 종료된 경기에서 가장 많이 득점한 팀, 같으면 마지막으로 득점한(타임라인 id 가 큰) 팀.
-- 삭제된 팀도 재집계처럼 id 를 그대로 저장한다(응답에서 팀 정보가 비어 나간다).
-- 로컬 테스트(H2 MySQL 모드)에서도 돌아야 해서 UPDATE ... JOIN 대신 상관 서브쿼리로 쓴다
UPDATE league_top_scorers lts
SET team_id = (SELECT gt.team_id
               FROM timelines t
                        JOIN lineup_players lp ON lp.id = t.scorer_id
                        JOIN game_teams gt ON gt.id = lp.game_team_id
                        JOIN games g ON g.id = t.game_id
               WHERE t.type = 'SCORE'
                 AND g.state = 'FINISHED'
                 AND g.league_id = lts.league_id
                 AND lp.player_id = lts.player_id
               GROUP BY gt.team_id
               ORDER BY SUM(t.score) DESC, MAX(t.id) DESC
               LIMIT 1)
WHERE team_id IS NULL;
