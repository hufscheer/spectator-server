package com.sports.server.command.league.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.sports.server.support.ServiceTest;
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

@Sql("/league-top-scorer-backfill-fixture.sql")
@DisplayName("V28 마이그레이션은 비어 있는 득점왕 team_id 를")
class LeagueTopScorerTeamBackfillMigrationTest extends ServiceTest {

    private static final String MIGRATION = "db/migration/prod/V28__backfill_team_id_of_league_top_scorers.sql";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private LeagueTopScorerService leagueTopScorerService;

    @Test
    void 재집계와_같은_팀으로_채우고_두_번_돌려도_같다() throws Exception {
        // given: V26 이전 상태
        Map<String, Long> before = readTeamIds();
        assertThat(before.get("1:1")).isNull();
        assertThat(before.get("1:5")).isEqualTo(2L);

        // when
        runMigration();
        Map<String, Long> filled = readTeamIds();

        // then
        assertThat(filled.get("1:1")).as("같은 득점이면 마지막으로 득점한 팀2").isEqualTo(2L);
        assertThat(filled.get("1:2")).as("득점이 많은 팀3").isEqualTo(3L);
        assertThat(filled.get("1:3")).as("삭제된 팀4도 id 를 채운다").isEqualTo(4L);
        assertThat(filled.get("1:4")).as("종료되지 않은 경기만 있으면 그대로 NULL").isNull();
        assertThat(filled.get("1:5")).as("이미 채워진 값은 건드리지 않는다").isEqualTo(2L);
        assertThat(filled.get("1:6")).as("다른 대회(팀5) 득점이 섞이지 않는다").isEqualTo(3L);
        assertThat(filled.get("2:6")).as("대회2는 팀5").isEqualTo(5L);
        assertThat(filled.get("3:7")).as("농구는 개수가 아니라 점수 합(5 대 3)으로 팀1").isEqualTo(1L);

        // 멱등
        runMigration();
        assertThat(readTeamIds()).isEqualTo(filled);

        // 재집계가 같은 팀을 고른다
        Map<String, Long> fromMigration = new HashMap<>(filled);
        for (Long leagueId : new Long[]{1L, 2L, 3L}) {
            leagueTopScorerService.updateTopScorersForLeague(leagueId);
        }
        Map<String, Long> recalculated = readTeamIds();

        assertThat(recalculated).doesNotContainKey("1:4");
        for (String key : new String[]{"1:1", "1:2", "1:3", "1:6", "2:6", "3:7"}) {
            assertThat(recalculated.get(key)).as("재집계 " + key).isEqualTo(fromMigration.get(key));
        }
    }

    private void runMigration() throws Exception {
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource(MIGRATION));
        }
    }

    private Map<String, Long> readTeamIds() {
        Map<String, Long> result = new HashMap<>();
        jdbcTemplate.query("SELECT league_id, player_id, team_id FROM league_top_scorers", rs -> {
            String key = rs.getLong("league_id") + ":" + rs.getLong("player_id");
            long teamId = rs.getLong("team_id");
            result.put(key, rs.wasNull() ? null : teamId);
        });
        return result;
    }
}
