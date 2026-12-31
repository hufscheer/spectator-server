package com.sports.server.query.dto;

/**
 * 팀 소속(라인업의 game_team 기준)으로 뛴 경기에서 선수가 쌓은 득점 또는 도움 수.
 */
public record TeamPlayerStatCount(
        Long teamId,
        Long playerId,
        String playerName,
        Long count
) {
}
