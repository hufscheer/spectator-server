package com.sports.server.query.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.sports.server.support.ServiceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

// 득점왕 저장 행이 남아 있어도 삭제된 대회는 빈 목록이다
@Sql({"/bracket-fixture.sql", "/soft-deleted-league-fixture.sql"})
class LeagueTopScorerSoftDeletedQueryTest extends ServiceTest {

    private static final Long DELETED_LEAGUE_ID = 3L;

    @Autowired
    private LeagueQueryService leagueQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void 삭제된_대회는_저장_행이_남아_있어도_빈_목록이_나온다() {
        Integer rows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM league_top_scorers WHERE league_id = ?", Integer.class, DELETED_LEAGUE_ID);
        assertThat(rows).isEqualTo(1);

        assertThat(leagueQueryService.findTop20ScorersByLeagueId(DELETED_LEAGUE_ID)).isEmpty();
        assertThat(leagueQueryService.findTop20AssistsByLeagueId(DELETED_LEAGUE_ID)).isEmpty();
    }

    @Test
    void 살아_있는_대회는_저장된_득점왕이_나온다() {
        jdbcTemplate.update("UPDATE leagues SET is_deleted = 0 WHERE id = ?", DELETED_LEAGUE_ID);

        assertThat(leagueQueryService.findTop20ScorersByLeagueId(DELETED_LEAGUE_ID)).hasSize(1);
    }

    @Test
    void 없는_대회는_빈_목록이_나온다() {
        assertThat(leagueQueryService.findTop20ScorersByLeagueId(999L)).isEmpty();
    }
}
