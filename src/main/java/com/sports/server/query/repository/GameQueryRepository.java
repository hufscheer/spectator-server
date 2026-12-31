package com.sports.server.query.repository;

import com.sports.server.command.game.domain.Game;
import com.sports.server.command.game.exception.GameErrorMessages;
import com.sports.server.command.league.domain.League;
import com.sports.server.common.exception.NotFoundException;
import com.sports.server.query.dto.GameTeamGameInfoDto;
import com.sports.server.query.dto.TeamGameRow;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface GameQueryRepository extends Repository<Game, Long> {
    Optional<Game> findById(Long id);

    // 팀까지 한 번에 읽는다. 팀을 나중에 지연 로딩하면 지워진 팀(@Where)에서 EntityNotFoundException 이 난다.
    // 지워진 팀의 경기 팀은 이 조인에서 빠진다 (경기 단건·목록 조회와 같은 동작)
    @Query(
            "SELECT g FROM Game g "
                    + "JOIN FETCH g.league "
                    + "JOIN FETCH g.gameTeams gt "
                    + "JOIN FETCH gt.team "
                    + "WHERE fk(g.league) in :leagueIds "
                    + "AND g.state = 'PLAYING'"
    )
    List<Game> findPlayingGamesByLeagueIdsWithGameTeams(@Param("leagueIds") List<Long> leagueIds);

    @Query(
            "SELECT g FROM Game g "
                    + "JOIN FETCH g.league "
                    + "JOIN FETCH g.gameTeams gt "
                    + "JOIN FETCH gt.team "
                    + "WHERE g.league=:league"
    )
    List<Game> findByLeagueWithGameTeams(@Param("league") League league);

    @Query(
            "SELECT new com.sports.server.query.dto.GameTeamGameInfoDto(gt.id, g.id, g.name, l.id, l.name) "
                    + "FROM Game g "
                    + "JOIN g.league l "
                    + "JOIN g.gameTeams gt "
                    + "WHERE gt.id IN :gameTeamIds"
    )
    List<GameTeamGameInfoDto> findGameInfoByGameTeamIds(@Param("gameTeamIds") List<Long> gameTeamIds);

    @Query(
            "SELECT g FROM Game g "
                    + "JOIN FETCH g.league l "
                    + "JOIN FETCH g.gameTeams gt "
                    + "JOIN FETCH gt.team "
                    + "WHERE g.id IN ("
                    + "  SELECT g2.id FROM Game g2 "
                    + "  JOIN g2.gameTeams gt2 "
                    + "  WHERE fk(gt2.team) = :teamId"
                    + ") "
                    + "ORDER BY g.id DESC")
    List<Game> findGamesByTeamId(@Param("teamId") Long teamId);

    @Query("SELECT g FROM Game g " +
            "JOIN FETCH g.league " +
            "JOIN FETCH g.gameTeams gt " +
            "JOIN FETCH gt.team " +
            "WHERE g.id = :gameId")
    Optional<Game> findGameDetailsById(@Param("gameId") Long gameId);

    // 삭제된 대회의 경기는 없는 경기로 본다. 경기 단건 조회(findGameDetailsById)와 같은 기준이다
    @Query("SELECT g FROM Game g JOIN FETCH g.league l WHERE g.id = :gameId AND l.isDeleted = false")
    Optional<Game> findByIdWithActiveLeague(@Param("gameId") Long gameId);

    default Game getActiveGame(Long gameId) {
        return findByIdWithActiveLeague(gameId)
                .orElseThrow(() -> new NotFoundException(GameErrorMessages.GAME_NOT_FOUND_EXCEPTION));
    }

    @Query("SELECT g FROM Game g JOIN FETCH g.league WHERE fk(g.league) IN :leagueIds ORDER BY g.startTime ASC, g.id ASC")
    List<Game> findAllByLeagueIds(@Param("leagueIds") List<Long> leagueIds);

    @Query(value = """
            SELECT g.id
            FROM (
                SELECT g_inner.id,
                       gt.team_id,
                       ROW_NUMBER() OVER (
                           PARTITION BY gt.team_id
                           ORDER BY g_inner.start_time DESC, g_inner.id DESC
                       ) as rn
                FROM games g_inner
                JOIN game_teams gt ON g_inner.id = gt.game_id
                JOIN leagues l ON g_inner.league_id = l.id AND l.is_deleted = 0
                WHERE gt.team_id IN :teamIds
            ) g
            WHERE g.rn <= :limit
            """, nativeQuery = true)
    List<Long> findRecentGameIdsByTeamIds(@Param("teamIds") List<Long> teamIds, @Param("limit") int limit);

    @Query("SELECT g FROM Game g JOIN FETCH g.league WHERE g.id IN :gameIds")
    List<Game> findAllByIdsWithLeague(@Param("gameIds") List<Long> gameIds);

    // 팀 기록: 팀이 참가한 경기의 양 팀 행을 모두 준다. 삭제된 대회의 경기는 뺀다.
    // 상대 팀이 삭제됐어도 행이 빠지지 않게 팀은 fk() 로만 읽는다
    @Query("SELECT new com.sports.server.query.dto.TeamGameRow(" +
            "       g.id, g.name, g.startTime, g.state, l.id, l.name, " +
            "       gt.id, cast(fk(gt.team) as long), gt.score, gt.pkScore, gt.result) " +
            "FROM GameTeam gt " +
            "JOIN gt.game g " +
            "JOIN g.league l " +
            "WHERE l.isDeleted = false " +
            "AND g.id IN (SELECT gt2.game.id FROM GameTeam gt2 WHERE fk(gt2.team) IN :teamIds)")
    List<TeamGameRow> findTeamGameRowsByTeamIds(@Param("teamIds") List<Long> teamIds);
}
