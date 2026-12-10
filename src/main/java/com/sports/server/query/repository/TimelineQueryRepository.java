package com.sports.server.query.repository;

import com.sports.server.command.team.domain.PlayerGoalCount;
import com.sports.server.command.team.domain.PlayerGoalCountWithRank;
import com.sports.server.command.timeline.domain.OwnGoalTimeline;
import com.sports.server.command.timeline.domain.ScoreTimeline;
import com.sports.server.command.timeline.domain.Timeline;
import com.sports.server.query.dto.PlayerAssistCountWithRank;
import com.sports.server.query.dto.PlayerTeamAssistCount;
import com.sports.server.query.dto.PlayerTeamGoalCount;
import com.sports.server.query.dto.TeamPlayerStatCount;
import com.sports.server.query.dto.TeamTopScorerResult;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface TimelineQueryRepository extends Repository<Timeline, Long> {

    // 결과가 정해진 경기. 팀이 둘이 아닌 경기는 종료돼도 결과가 없다
    String DECIDED_RESULTS = "com.sports.server.command.game.domain.GameResult.WIN, "
            + "com.sports.server.command.game.domain.GameResult.DRAW, "
            + "com.sports.server.command.game.domain.GameResult.LOSE";

    @Query("select t from Timeline t " +
            "join fetch t.game g " +
            "where t.game.id = :gameId " +
            "order by t.recordedAt desc, t.id desc")
    List<Timeline> findByGameId(Long gameId);

    @Query("SELECT st FROM ScoreTimeline st JOIN FETCH st.scorer sc JOIN FETCH sc.gameTeam WHERE st.game.id = :gameId")
    List<ScoreTimeline> findScoreTimelinesByGameId(@Param("gameId") Long gameId);

    @Query("SELECT ogt FROM OwnGoalTimeline ogt JOIN FETCH ogt.scorer sc JOIN FETCH sc.gameTeam WHERE ogt.game.id = :gameId")
    List<OwnGoalTimeline> findOwnGoalTimelinesByGameId(@Param("gameId") Long gameId);

    @Query("SELECT COALESCE(SUM(st.score), 0) FROM ScoreTimeline st WHERE st.scorer.player.id = :playerId")
    int countTotalGoalsByPlayerId(@Param("playerId") Long playerId);

    @Query("SELECT new com.sports.server.command.team.domain.PlayerGoalCount(st.scorer.player.id, SUM(st.score)) " +
            "FROM ScoreTimeline st " +
            "WHERE st.scorer.player.id IN :playerIds " +
            "GROUP BY st.scorer.player.id")
    List<PlayerGoalCount> countTotalGoalsByPlayerId(@Param("playerIds") List<Long> playerIds);

    @Query("SELECT new com.sports.server.command.team.domain.PlayerGoalCount(st.scorer.player.id, SUM(st.score)) " +
            "FROM ScoreTimeline st " +
            "WHERE st.scorer.player.id IN :playerIds " +
            "AND fk(st.scorer.gameTeam.team) = :teamId " +
            "GROUP BY st.scorer.player.id")
    List<PlayerGoalCount> countTotalGoalsByPlayerIdInTeam(@Param("playerIds") List<Long> playerIds,
                                                          @Param("teamId") Long teamId);

    @Query("""
            SELECT new com.sports.server.query.dto.TeamTopScorerResult(
                cast(fk(sc.gameTeam.team) as long),
                new com.sports.server.command.team.domain.PlayerGoalCountWithRank(
                    p.id, p.studentNumber, p.name, SUM(st.score),
                    RANK() OVER (PARTITION BY fk(sc.gameTeam.team) ORDER BY SUM(st.score) DESC)
                )
            )
            FROM ScoreTimeline st
            JOIN st.scorer sc
            JOIN sc.player p
            WHERE fk(sc.gameTeam.team) IN :teamIds
            GROUP BY fk(sc.gameTeam.team), p.id, p.studentNumber, p.name
            HAVING SUM(st.score) > 0
            ORDER BY fk(sc.gameTeam.team), SUM(st.score) DESC, p.name ASC
            """)
    List<TeamTopScorerResult> findTopScorersByTeamIds(@Param("teamIds") List<Long> teamIds);

    @Query("SELECT new com.sports.server.command.team.domain.PlayerGoalCountWithRank(" +
            "       p.id, " +
            "       p.studentNumber, " +
            "       p.name, " +
            "       SUM(st.score), " +
            "       RANK() OVER (ORDER BY SUM(st.score) DESC)) " +
            "FROM ScoreTimeline st " +
            "JOIN st.scorer sc " +
            "JOIN sc.player p " +
            "JOIN st.game g " +
            "WHERE fk(g.league) = :leagueId " +
            "AND g.state = com.sports.server.command.game.domain.GameState.FINISHED " +
            "GROUP BY p.id, p.studentNumber, p.name " +
            "HAVING SUM(st.score) > 0 " +
            "ORDER BY SUM(st.score) DESC, p.name ASC")
    List<PlayerGoalCountWithRank> findTopScorersByLeagueId(@Param("leagueId") Long leagueId, Pageable pageable);

    @Query("SELECT new com.sports.server.query.dto.PlayerTeamGoalCount(" +
            "       sc.player.id, cast(fk(sc.gameTeam.team) as long), SUM(st.score), MAX(st.id)) " +
            "FROM ScoreTimeline st " +
            "JOIN st.scorer sc " +
            "JOIN st.game g " +
            "WHERE fk(g.league) = :leagueId " +
            "AND g.state = com.sports.server.command.game.domain.GameState.FINISHED " +
            "AND sc.player.id IN :playerIds " +
            "GROUP BY sc.player.id, fk(sc.gameTeam.team)")
    List<PlayerTeamGoalCount> countLeagueGoalsByPlayerAndTeam(@Param("leagueId") Long leagueId,
                                                              @Param("playerIds") List<Long> playerIds);

    @Query("SELECT new com.sports.server.query.dto.PlayerAssistCountWithRank(" +
            "       p.id, " +
            "       p.studentNumber, " +
            "       p.name, " +
            "       COUNT(st.id), " +
            "       RANK() OVER (ORDER BY COUNT(st.id) DESC)) " +
            "FROM ScoreTimeline st " +
            "JOIN st.assistLineupPlayer ap " +
            "JOIN ap.player p " +
            "JOIN st.game g " +
            "WHERE fk(g.league) = :leagueId " +
            "AND g.state = com.sports.server.command.game.domain.GameState.FINISHED " +
            "GROUP BY p.id, p.studentNumber, p.name " +
            "ORDER BY COUNT(st.id) DESC, p.name ASC")
    List<PlayerAssistCountWithRank> findTopAssistsByLeagueId(@Param("leagueId") Long leagueId, Pageable pageable);

    @Query("SELECT new com.sports.server.query.dto.PlayerTeamAssistCount(" +
            "       ap.player.id, cast(fk(ap.gameTeam.team) as long), COUNT(st.id), MAX(st.id)) " +
            "FROM ScoreTimeline st " +
            "JOIN st.assistLineupPlayer ap " +
            "JOIN st.game g " +
            "WHERE fk(g.league) = :leagueId " +
            "AND g.state = com.sports.server.command.game.domain.GameState.FINISHED " +
            "AND ap.player.id IN :playerIds " +
            "GROUP BY ap.player.id, fk(ap.gameTeam.team)")
    List<PlayerTeamAssistCount> countLeagueAssistsByPlayerAndTeam(@Param("leagueId") Long leagueId,
                                                                  @Param("playerIds") List<Long> playerIds);

    // 팀 기록: 종료되어 결과가 정해진 경기에서 그 팀 라인업으로 기록한 득점(농구는 점수 합).
    // 자책골과 승부차기는 다른 타임라인이라 빠진다
    @Query("SELECT new com.sports.server.query.dto.TeamPlayerStatCount(" +
            "       cast(fk(gt.team) as long), p.id, p.name, SUM(st.score)) " +
            "FROM ScoreTimeline st " +
            "JOIN st.scorer sc " +
            "JOIN sc.gameTeam gt " +
            "JOIN sc.player p " +
            "JOIN st.game g " +
            "JOIN g.league l " +
            "WHERE fk(gt.team) IN :teamIds " +
            "AND g.state = com.sports.server.command.game.domain.GameState.FINISHED " +
            "AND gt.result IN (" + DECIDED_RESULTS + ") " +
            "AND l.isDeleted = false " +
            "GROUP BY fk(gt.team), p.id, p.name " +
            "HAVING SUM(st.score) > 0")
    List<TeamPlayerStatCount> countFinishedGoalsByTeamAndPlayer(@Param("teamIds") List<Long> teamIds);

    // 팀 기록: 종료되어 결과가 정해진 경기에서 그 팀 라인업으로 기록한 도움. 득점 1건당 도움 1이다
    @Query("SELECT new com.sports.server.query.dto.TeamPlayerStatCount(" +
            "       cast(fk(gt.team) as long), p.id, p.name, COUNT(st.id)) " +
            "FROM ScoreTimeline st " +
            "JOIN st.assistLineupPlayer ap " +
            "JOIN ap.gameTeam gt " +
            "JOIN ap.player p " +
            "JOIN st.game g " +
            "JOIN g.league l " +
            "WHERE fk(gt.team) IN :teamIds " +
            "AND g.state = com.sports.server.command.game.domain.GameState.FINISHED " +
            "AND gt.result IN (" + DECIDED_RESULTS + ") " +
            "AND l.isDeleted = false " +
            "GROUP BY fk(gt.team), p.id, p.name")
    List<TeamPlayerStatCount> countFinishedAssistsByTeamAndPlayer(@Param("teamIds") List<Long> teamIds);

}
