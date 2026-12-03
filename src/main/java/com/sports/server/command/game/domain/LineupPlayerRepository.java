package com.sports.server.command.game.domain;

import com.sports.server.command.player.domain.Player;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LineupPlayerRepository extends JpaRepository<LineupPlayer, Long> {
    boolean existsByGameTeamAndPlayer(GameTeam gameTeam, Player player);

    boolean existsByPlayer(Player player);

    @Query("SELECT lp FROM LineupPlayer lp JOIN lp.gameTeam gt JOIN gt.game g "
            + "WHERE fk(gt.team) = :teamId AND fk(lp.player) IN :playerIds AND g.state = :state")
    List<LineupPlayer> findAllByTeamAndPlayersInGameState(@Param("teamId") Long teamId,
                                                          @Param("playerIds") Collection<Long> playerIds,
                                                          @Param("state") GameState state);
}
