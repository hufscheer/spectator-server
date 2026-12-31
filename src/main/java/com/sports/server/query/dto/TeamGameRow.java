package com.sports.server.query.dto;

import com.sports.server.command.game.domain.GameResult;
import com.sports.server.command.game.domain.GameState;
import java.time.LocalDateTime;

/**
 * 팀 기록 계산용 경기 참가 행. 한 경기의 양 팀이 각각 한 행이다.
 */
public record TeamGameRow(
        Long gameId,
        String gameName,
        LocalDateTime startTime,
        GameState state,
        Long leagueId,
        String leagueName,
        Long gameTeamId,
        Long teamId,
        int score,
        int pkScore,
        GameResult result
) {
}
