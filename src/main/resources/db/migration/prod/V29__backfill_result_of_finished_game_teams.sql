-- 종료됐는데 결과(game_teams.result)가 비어 있는 경기의 결과를 점수로 채운다.
-- 규칙은 경기 종료 때와 같다(Game.updateResult): 팀이 둘인 경기만, 정규 점수가 높은 팀이 이기고,
-- 같으면 승부차기를 한 경기(is_pk_taken)만 승부차기 점수로 가리고, 그래도 같으면 무승부다.
-- 비어 있는 행만 채우므로 두 번 돌려도 결과가 같다.
-- MySQL 은 UPDATE 대상 테이블을 서브쿼리에서 다시 읽지 못해서, 채울 값을 작업 테이블에 먼저 모은다.
-- 로컬 테스트(H2 MySQL 모드)에서도 돌아야 해서 UPDATE ... JOIN 은 쓰지 않는다
DROP TABLE IF EXISTS game_team_result_backfill_v29;

CREATE TABLE game_team_result_backfill_v29 AS
SELECT gt.id AS game_team_id,
       CASE
           WHEN gt.score > opponent.score THEN 'WIN'
           WHEN gt.score < opponent.score THEN 'LOSE'
           WHEN g.is_pk_taken = TRUE AND gt.pk_score > opponent.pk_score THEN 'WIN'
           WHEN g.is_pk_taken = TRUE AND gt.pk_score < opponent.pk_score THEN 'LOSE'
           ELSE 'DRAW'
           END AS result
FROM game_teams gt
         JOIN games g ON g.id = gt.game_id
         JOIN game_teams opponent ON opponent.game_id = gt.game_id AND opponent.id <> gt.id
WHERE g.state = 'FINISHED'
  AND gt.result IS NULL
  AND gt.game_id IN (SELECT two.game_id
                     FROM game_teams two
                     GROUP BY two.game_id
                     HAVING COUNT(*) = 2);

UPDATE game_teams
SET result = (SELECT backfill.result
              FROM game_team_result_backfill_v29 backfill
              WHERE backfill.game_team_id = game_teams.id)
WHERE id IN (SELECT backfill.game_team_id FROM game_team_result_backfill_v29 backfill);

DROP TABLE game_team_result_backfill_v29;
