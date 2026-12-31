package com.sports.server.query.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.sports.server.command.game.domain.GameResult;
import com.sports.server.command.league.domain.SportType;
import com.sports.server.query.dto.response.TeamRecordDetailResponse;
import com.sports.server.query.dto.response.TeamRecordDetailResponse.GameRecord;
import com.sports.server.query.dto.response.TeamRecordResponse;
import com.sports.server.support.ServiceTest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;

@Sql("/team-record-fixture.sql")
@DisplayName("팀 기록은")
class TeamRecordQueryServiceTest extends ServiceTest {

    private static final Long TEAM_A = 1L;
    private static final Long TEAM_B = 2L;
    private static final Long TEAM_C = 3L;
    private static final Long TEAM_D = 4L;
    private static final Long TEAM_F = 6L;
    private static final Long ORGANIZATION_ID = 1L;

    @Autowired
    private TeamRecordQueryService teamRecordQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Nested
    @DisplayName("팀 성적을")
    class TeamRecord {

        @Test
        void 대회_구분_없이_종료되어_결과가_정해진_경기만_센다() {
            // 경기1~6 이 대상이다. 진행 중(7), 예정(8), 삭제된 대회(9), 상대가 없어 결과가 없는 경기(10)는 빠진다
            TeamRecordResponse.Record record = teamRecordQueryService.getTeamRecordDetail(TEAM_A).record();

            assertThat(record.gameCount()).isEqualTo(6);
            assertThat(record.winCount()).isEqualTo(3);
            assertThat(record.drawCount()).isEqualTo(2);
            assertThat(record.loseCount()).isEqualTo(1);
        }

        @Test
        void 축구는_승3_무1_패0_으로_승점을_준다() {
            TeamRecordResponse.Record record = teamRecordQueryService.getTeamRecordDetail(TEAM_A).record();

            assertThat(record.points()).isEqualTo(3 * 3 + 2);
        }

        @Test
        void 득점과_실점은_정규_점수만_세고_득실은_그_차이다() {
            // 경기4 는 1:1 뒤 승부차기 4:3 승이다. 승부차기 점수는 득실에 넣지 않는다
            TeamRecordResponse.Record record = teamRecordQueryService.getTeamRecordDetail(TEAM_A).record();

            assertThat(record.goalsFor()).isEqualTo(2 + 1 + 0 + 1 + 3 + 2);
            assertThat(record.goalsAgainst()).isEqualTo(1 + 1 + 2 + 1 + 0 + 2);
            assertThat(record.goalDifference()).isEqualTo(9 - 7);
        }

        @Test
        void 승부차기로_갈린_경기는_경기_결과를_따른다() {
            TeamRecordResponse.Record recordB = teamRecordQueryService.getTeamRecordDetail(TEAM_B).record();

            // 팀B: 경기1 패, 경기3 승, 경기4 승부차기 패, 경기6 무
            assertThat(recordB.gameCount()).isEqualTo(4);
            assertThat(recordB.winCount()).isEqualTo(1);
            assertThat(recordB.drawCount()).isEqualTo(1);
            assertThat(recordB.loseCount()).isEqualTo(2);
            assertThat(recordB.points()).isEqualTo(4);
            assertThat(recordB.goalsFor()).isEqualTo(6);
            assertThat(recordB.goalsAgainst()).isEqualTo(5);
        }

        @Test
        void 농구는_승점을_주지_않는다() {
            TeamRecordResponse.Record record = teamRecordQueryService.getTeamRecordDetail(TEAM_D).record();

            assertThat(record.points()).isNull();
            assertThat(record.gameCount()).isEqualTo(2);
            assertThat(record.winCount()).isEqualTo(1);
            assertThat(record.loseCount()).isEqualTo(1);
            assertThat(record.goalsFor()).isEqualTo(140);
            assertThat(record.goalsAgainst()).isEqualTo(135);
            assertThat(record.goalDifference()).isEqualTo(5);
        }

        @Test
        void 경기가_없으면_모두_0이다() {
            TeamRecordDetailResponse detail = teamRecordQueryService.getTeamRecordDetail(TEAM_F);

            assertThat(detail.record())
                    .isEqualTo(new TeamRecordResponse.Record(0, 0, 0, 0, 0, 0, 0, 0));
            assertThat(detail.recentResults()).isEmpty();
            assertThat(detail.games()).isEmpty();
        }

        @Test
        void 결과가_고쳐지거나_종료가_취소되면_바로_반영된다() {
            // 경기1 을 무승부로 고치고, 경기5 를 진행 중으로 되돌린다
            jdbcTemplate.update("UPDATE game_teams SET result = 'DRAW' WHERE id IN (1, 2)");
            jdbcTemplate.update("UPDATE games SET state = 'PLAYING' WHERE id = 5");
            jdbcTemplate.update("UPDATE game_teams SET result = null WHERE id IN (9, 10)");

            TeamRecordResponse.Record record = teamRecordQueryService.getTeamRecordDetail(TEAM_A).record();

            assertThat(record.gameCount()).isEqualTo(5);
            assertThat(record.winCount()).isEqualTo(1);
            assertThat(record.drawCount()).isEqualTo(3);
            assertThat(record.points()).isEqualTo(3 + 3);
        }
    }

    @Nested
    @DisplayName("최근 경기 결과를")
    class RecentResults {

        @Test
        void 종료_경기_최신순으로_5개까지_준다() {
            // 경기5와 6은 시작 시각이 같아 id 가 큰 경기6 이 먼저다. 6번째인 경기1 은 빠진다
            List<TeamRecordResponse.RecentResult> recent = teamRecordQueryService.getTeamRecordDetail(TEAM_A)
                    .recentResults();

            assertThat(recent)
                    .extracting(TeamRecordResponse.RecentResult::gameId, TeamRecordResponse.RecentResult::result)
                    .containsExactly(
                            tuple(6L, GameResult.DRAW),
                            tuple(5L, GameResult.WIN),
                            tuple(4L, GameResult.WIN),
                            tuple(3L, GameResult.LOSE),
                            tuple(2L, GameResult.DRAW)
                    );
        }

        @Test
        void 종료_경기가_5개보다_적으면_있는_만큼_준다() {
            List<TeamRecordResponse.RecentResult> recent = teamRecordQueryService.getTeamRecordDetail(TEAM_D)
                    .recentResults();

            assertThat(recent)
                    .extracting(TeamRecordResponse.RecentResult::gameId, TeamRecordResponse.RecentResult::result)
                    .containsExactly(tuple(12L, GameResult.LOSE), tuple(11L, GameResult.WIN));
        }
    }

    @Nested
    @DisplayName("득점왕과 도움왕을")
    class Leaders {

        @Test
        void 동점이면_이름_가나다순으로_한_명만_준다() {
            // 팀A 득점: 가나다 3, 박영희 3, 김철수 2
            TeamRecordResponse.TopScorer topScorer = teamRecordQueryService.getTeamRecordDetail(TEAM_A).topScorer();

            assertThat(topScorer).isEqualTo(new TeamRecordResponse.TopScorer(2L, "가나다", 3));
        }

        @Test
        void 지금은_다른_팀인_선수도_그_팀으로_뛴_기록이면_센다() {
            // 박영희는 지금 팀B 소속이지만 팀A 로 뛴 경기에서 도움 3개를 기록했다
            TeamRecordResponse.TopAssister topAssister = teamRecordQueryService.getTeamRecordDetail(TEAM_A)
                    .topAssister();

            assertThat(topAssister).isEqualTo(new TeamRecordResponse.TopAssister(3L, "박영희", 3));
        }

        @Test
        void 같은_선수라도_다른_팀으로_뛴_기록은_그_팀에_센다() {
            // 팀B 득점: 이민수 2(경기1, 경기6), 박영희 1(경기3)
            TeamRecordResponse.TopScorer topScorer = teamRecordQueryService.getTeamRecordDetail(TEAM_B).topScorer();

            assertThat(topScorer).isEqualTo(new TeamRecordResponse.TopScorer(4L, "이민수", 2));
        }

        @Test
        void 도움왕도_동점이면_이름_가나다순으로_한_명만_준다() {
            // 가나다가 경기4 에서 도움 3개를 더해 박영희(3)와 같아진다
            for (int minute = 30; minute <= 50; minute += 10) {
                jdbcTemplate.update("INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, "
                        + "assist_lineup_player_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2) "
                        + "VALUES ('SCORE', 4, 'SECOND_HALF', ?, 9, 7, 1, 7, 1, 8, 1)", minute);
            }

            TeamRecordResponse.TopAssister topAssister = teamRecordQueryService.getTeamRecordDetail(TEAM_A)
                    .topAssister();

            assertThat(topAssister).isEqualTo(new TeamRecordResponse.TopAssister(2L, "가나다", 3));
        }

        @Test
        void 기록이_없으면_null_이다() {
            TeamRecordDetailResponse teamB = teamRecordQueryService.getTeamRecordDetail(TEAM_B);
            TeamRecordDetailResponse teamF = teamRecordQueryService.getTeamRecordDetail(TEAM_F);

            assertThat(teamB.topAssister()).isNull();
            assertThat(teamF.topScorer()).isNull();
            assertThat(teamF.topAssister()).isNull();
        }

        @Test
        void 농구_득점왕은_점수_합으로_센다() {
            TeamRecordDetailResponse teamD = teamRecordQueryService.getTeamRecordDetail(TEAM_D);

            assertThat(teamD.topScorer()).isEqualTo(new TeamRecordResponse.TopScorer(7L, "최농구", 5));
            assertThat(teamD.topAssister()).isNull();
        }
    }

    @Nested
    @DisplayName("경기 기록을")
    class Games {

        @Test
        void 삭제된_대회를_뺀_전체_경기를_최신순으로_주고_결과는_종료_경기만_채운다() {
            List<GameRecord> games = teamRecordQueryService.getTeamRecordDetail(TEAM_A).games();

            assertThat(games)
                    .extracting(GameRecord::gameId, GameRecord::state, GameRecord::result)
                    .containsExactly(
                            tuple(8L, "SCHEDULED", null),
                            tuple(7L, "PLAYING", null),
                            tuple(6L, "FINISHED", GameResult.DRAW),
                            tuple(5L, "FINISHED", GameResult.WIN),
                            tuple(4L, "FINISHED", GameResult.WIN),
                            tuple(3L, "FINISHED", GameResult.LOSE),
                            tuple(2L, "FINISHED", GameResult.DRAW),
                            tuple(1L, "FINISHED", GameResult.WIN),
                            tuple(10L, "FINISHED", null)
                    );
        }

        @Test
        void 양_팀_점수와_상대_팀을_준다() {
            GameRecord pkGame = findGame(teamRecordQueryService.getTeamRecordDetail(TEAM_A).games(), 4L);

            assertThat(pkGame.score()).isEqualTo(1);
            assertThat(pkGame.pkScore()).isEqualTo(4);
            assertThat(pkGame.leagueName()).isEqualTo("축구 리그2");
            assertThat(pkGame.opponent())
                    .isEqualTo(new TeamRecordDetailResponse.Opponent(TEAM_B, "팀B", "http://example.com/b.png", 1, 3));
        }

        @Test
        void 상대_팀이_삭제됐어도_이름을_준다() {
            GameRecord game = findGame(teamRecordQueryService.getTeamRecordDetail(TEAM_A).games(), 2L);

            assertThat(game.opponent().teamId()).isEqualTo(TEAM_C);
            assertThat(game.opponent().name()).isEqualTo("팀C");
            assertThat(game.opponent().score()).isEqualTo(1);
        }

        @Test
        void 상대_팀이_없는_경기는_opponent_가_null_이다() {
            GameRecord game = findGame(teamRecordQueryService.getTeamRecordDetail(TEAM_A).games(), 10L);

            assertThat(game.opponent()).isNull();
        }

        private GameRecord findGame(List<GameRecord> games, Long gameId) {
            return games.stream().filter(g -> g.gameId().equals(gameId)).findFirst().orElseThrow();
        }
    }

    @Nested
    @DisplayName("선수 기록을")
    class Players {

        @Test
        void 현재_소속_선수만_등번호순으로_주고_그_팀으로_뛴_종료_경기의_득점과_도움을_센다() {
            // 김철수: 자책골(경기3), 승부차기(경기4), 진행 중 경기7, 삭제된 대회 경기9 는 세지 않는다
            // 김민준: 진행 중 경기7 의 도움만 있어 0 이다
            List<TeamRecordDetailResponse.PlayerRecord> players = teamRecordQueryService
                    .getTeamRecordDetail(TEAM_A).players();

            assertThat(players)
                    .extracting(TeamRecordDetailResponse.PlayerRecord::name,
                            TeamRecordDetailResponse.PlayerRecord::jerseyNumber,
                            TeamRecordDetailResponse.PlayerRecord::goalCount,
                            TeamRecordDetailResponse.PlayerRecord::assistCount)
                    .containsExactly(
                            tuple("김민준", 3, 0, 0),
                            tuple("가나다", 7, 3, 0),
                            tuple("김철수", 10, 2, 1),
                            tuple("나현", null, 0, 0)
                    );
        }
    }

    @Nested
    @DisplayName("목록 조회는")
    class ListQuery {

        @Test
        void 조건에_맞는_팀마다_같은_기준으로_계산한다() {
            List<TeamRecordResponse> records = teamRecordQueryService.getTeamRecords(null, SportType.SOCCER,
                    ORGANIZATION_ID);

            assertThat(records)
                    .extracting(TeamRecordResponse::teamId)
                    .containsExactlyInAnyOrder(TEAM_A, TEAM_B, TEAM_F);

            TeamRecordResponse teamA = records.stream().filter(r -> r.teamId().equals(TEAM_A)).findFirst()
                    .orElseThrow();
            TeamRecordResponse teamB = records.stream().filter(r -> r.teamId().equals(TEAM_B)).findFirst()
                    .orElseThrow();
            assertThat(teamA.record()).isEqualTo(teamRecordQueryService.getTeamRecordDetail(TEAM_A).record());
            assertThat(teamA.topScorer().playerName()).isEqualTo("가나다");
            assertThat(teamA.recentResults()).hasSize(5);
            assertThat(teamB.record().gameCount()).isEqualTo(4);
            assertThat(teamB.topScorer().playerName()).isEqualTo("이민수");
        }
    }

    @Nested
    @DisplayName("결과가 정해지지 않은 경기와 경계 사례에서")
    class EdgeCases {

        @Test
        void 결과_없이_끝난_경기의_득점과_도움은_세지_않는다() {
            // 경기10 은 팀A 혼자라 종료돼도 결과가 없다. 나현 4골, 김민준 도움 4개를 넣는다
            insertLineup(20L, 19L, 5L);
            insertLineup(21L, 19L, 6L);
            for (int minute = 10; minute <= 40; minute += 10) {
                insertScore(10L, minute, 20L, 21L, 1, 19L, 19L);
            }

            TeamRecordDetailResponse detail = teamRecordQueryService.getTeamRecordDetail(TEAM_A);

            assertThat(detail.record().gameCount()).isEqualTo(6);
            assertThat(detail.topScorer()).isEqualTo(new TeamRecordResponse.TopScorer(2L, "가나다", 3));
            assertThat(detail.topAssister()).isEqualTo(new TeamRecordResponse.TopAssister(3L, "박영희", 3));
            assertThat(detail.players())
                    .filteredOn(player -> player.name().equals("나현") || player.name().equals("김민준"))
                    .allSatisfy(player -> {
                        assertThat(player.goalCount()).isZero();
                        assertThat(player.assistCount()).isZero();
                    });
        }

        @Test
        void 결과가_승무패가_아닌_경기는_성적과_득점에서_모두_뺀다() {
            // 경기1(팀A 2:1 승, 김철수 1골, 박영희 1골)의 결과를 NOT_DETERMINED 로 바꾼다
            jdbcTemplate.update("UPDATE game_teams SET result = 'NOT_DETERMINED' WHERE id IN (1, 2)");

            TeamRecordDetailResponse detail = teamRecordQueryService.getTeamRecordDetail(TEAM_A);

            assertThat(detail.record())
                    .isEqualTo(new TeamRecordResponse.Record(5, 2, 2, 1, 2 * 3 + 2, 7, 6, 1));
            assertThat(detail.games())
                    .filteredOn(game -> game.gameId().equals(1L))
                    .extracting(GameRecord::result)
                    .containsExactly((GameResult) null);
            assertThat(detail.players())
                    .filteredOn(player -> player.name().equals("김철수"))
                    .extracting(TeamRecordDetailResponse.PlayerRecord::goalCount)
                    .containsExactly(1);
        }

        @Test
        void 동점이면_선수_id_가_아니라_이름으로_고른다() {
            // id 가 가장 큰 가가(8)가 3골로 가나다(2), 박영희(3)와 같아진다. 이름은 가가가 가장 앞이다
            jdbcTemplate.update("INSERT INTO players (id, name, student_number) VALUES (8, '가가', '202100008')");
            insertLineup(22L, 7L, 8L);
            for (int minute = 30; minute <= 50; minute += 10) {
                insertScore(4L, minute, 22L, null, 1, 7L, 8L);
            }

            TeamRecordResponse.TopScorer topScorer = teamRecordQueryService.getTeamRecordDetail(TEAM_A).topScorer();

            assertThat(topScorer).isEqualTo(new TeamRecordResponse.TopScorer(8L, "가가", 3));
        }

        @Test
        void 삭제된_대회_경기의_도움은_세지_않는다() {
            // 삭제된 대회의 경기9 에서 김민준이 도움 4개를 기록했다
            insertLineup(23L, 17L, 6L);
            for (int minute = 30; minute <= 60; minute += 10) {
                insertScore(9L, minute, 18L, 23L, 1, 17L, 18L);
            }

            TeamRecordDetailResponse detail = teamRecordQueryService.getTeamRecordDetail(TEAM_A);

            assertThat(detail.topAssister()).isEqualTo(new TeamRecordResponse.TopAssister(3L, "박영희", 3));
            assertThat(detail.players())
                    .filteredOn(player -> player.name().equals("김민준"))
                    .extracting(TeamRecordDetailResponse.PlayerRecord::assistCount)
                    .containsExactly(0);
        }

        @Test
        void 농구_도움은_득점_건수로_센다() {
            // 정패스가 최농구의 2점슛을 도왔다
            jdbcTemplate.update("INSERT INTO players (id, name, student_number) VALUES (9, '정패스', '202100009')");
            jdbcTemplate.update("INSERT INTO team_players (id, team_id, player_id, jersey_number) VALUES (8, 4, 9, 5)");
            insertLineup(24L, 20L, 9L);
            insertScore(11L, 7, 19L, 24L, 2, 20L, 21L);

            TeamRecordDetailResponse detail = teamRecordQueryService.getTeamRecordDetail(TEAM_D);

            assertThat(detail.topScorer()).isEqualTo(new TeamRecordResponse.TopScorer(7L, "최농구", 7));
            assertThat(detail.topAssister()).isEqualTo(new TeamRecordResponse.TopAssister(9L, "정패스", 1));
            assertThat(detail.players())
                    .extracting(TeamRecordDetailResponse.PlayerRecord::name,
                            TeamRecordDetailResponse.PlayerRecord::goalCount,
                            TeamRecordDetailResponse.PlayerRecord::assistCount)
                    .containsExactly(tuple("정패스", 0, 1), tuple("최농구", 7, 0));
        }
    }

    private void insertLineup(Long id, Long gameTeamId, Long playerId) {
        jdbcTemplate.update("INSERT INTO lineup_players (id, game_team_id, player_id, jersey_number, is_captain, "
                + "state, is_playing, replaced_player_id) VALUES (?, ?, ?, null, FALSE, 'STARTER', TRUE, null)",
                id, gameTeamId, playerId);
    }

    private void insertScore(Long gameId, int minute, Long scorerId, Long assistId, int score,
                             Long gameTeam1Id, Long gameTeam2Id) {
        jdbcTemplate.update("INSERT INTO timelines (type, game_id, recorded_quarter, recorded_at, scorer_id, "
                        + "assist_lineup_player_id, score, game_team1_id, snapshot_score1, game_team2_id, snapshot_score2) "
                        + "VALUES ('SCORE', ?, 'SECOND_HALF', ?, ?, ?, ?, ?, 0, ?, 0)",
                gameId, minute, scorerId, assistId, score, gameTeam1Id, gameTeam2Id);
    }
}
