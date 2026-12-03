package com.sports.server.command.game.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.sports.server.command.game.domain.Game;
import com.sports.server.command.game.domain.GameTeam;
import com.sports.server.support.ServiceTest;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Sql("/game-result-backfill-fixture.sql")
@DisplayName("V29 마이그레이션은 종료됐는데 비어 있는 경기 결과를")
class GameResultBackfillMigrationTest extends ServiceTest {

    private static final String MIGRATION = "db/migration/prod/V29__backfill_result_of_finished_game_teams.sql";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void 경기_종료_규칙대로_채우고_두_번_돌려도_같다() throws Exception {
        // when
        runMigration();
        Map<Long, String> filled = readResults();

        // then
        assertThat(pair(filled, 1, 2)).as("정규 점수 2:1").containsExactly("WIN", "LOSE");
        assertThat(pair(filled, 3, 4)).as("뒤 팀이 0:3 으로 이김").containsExactly("LOSE", "WIN");
        assertThat(pair(filled, 5, 6)).as("1:1 무승부").containsExactly("DRAW", "DRAW");
        assertThat(pair(filled, 7, 8)).as("1:1 뒤 승부차기 3:4").containsExactly("LOSE", "WIN");
        assertThat(pair(filled, 9, 10)).as("승부차기까지 같으면 무승부").containsExactly("DRAW", "DRAW");
        assertThat(pair(filled, 11, 12)).as("승부차기를 안 한 경기는 pk_score 를 보지 않는다").containsExactly("DRAW", "DRAW");
        assertThat(filled.get(13L)).as("팀이 하나뿐인 경기는 그대로 NULL").isNull();
        assertThat(pair(filled, 14, 15)).as("진행 중인 경기는 그대로 NULL").containsExactly(null, null);
        assertThat(pair(filled, 16, 17)).as("이미 채워진 값은 건드리지 않는다").containsExactly("WIN", "LOSE");
        assertThat(pair(filled, 18, 19)).as("삭제된 대회의 경기도 채운다").containsExactly("WIN", "LOSE");

        // 멱등
        runMigration();
        assertThat(readResults()).isEqualTo(filled);

        // 경기 종료 로직(Game.updateResult)이 같은 결과를 낸다
        assertThat(resultsByDomain(1L, 2L, 3L, 4L, 5L, 6L, 10L))
                .allSatisfy((gameTeamId, result) ->
                        assertThat(result).as("game_team " + gameTeamId).isEqualTo(filled.get(gameTeamId)));
        assertThat(resultsByDomain(1L, 2L, 3L, 4L, 5L, 6L, 10L)).hasSize(14);
    }

    private Map<Long, String> resultsByDomain(Long... gameIds) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        return transaction.execute(status -> {
            Map<Long, String> results = new HashMap<>();
            for (Long gameId : gameIds) {
                Game game = entityManager.find(Game.class, gameId);
                game.resetResult();
                game.updateResult();
                for (GameTeam gameTeam : game.getGameTeams()) {
                    results.put(gameTeam.getId(), gameTeam.getResult() == null ? null : gameTeam.getResult().name());
                }
            }
            status.setRollbackOnly();
            return results;
        });
    }

    private String[] pair(Map<Long, String> results, long first, long second) {
        return new String[]{results.get(first), results.get(second)};
    }

    private void runMigration() throws Exception {
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource(MIGRATION));
        }
    }

    private Map<Long, String> readResults() {
        Map<Long, String> result = new HashMap<>();
        jdbcTemplate.query("SELECT id, result FROM game_teams", rs -> {
            result.put(rs.getLong("id"), rs.getString("result"));
        });
        return result;
    }
}
