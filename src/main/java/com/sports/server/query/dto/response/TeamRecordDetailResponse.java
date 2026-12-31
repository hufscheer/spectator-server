package com.sports.server.query.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sports.server.command.game.domain.GameResult;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 팀 탭 상세. 미리보기 필드에 경기 기록(전체 경기)과 선수 기록(현재 소속 선수)을 더한다.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record TeamRecordDetailResponse(
        Long teamId,
        String name,
        String logoImageUrl,
        String unit,
        String sportType,
        TeamRecordResponse.Record record,
        List<TeamRecordResponse.RecentResult> recentResults,
        TeamRecordResponse.TopScorer topScorer,
        TeamRecordResponse.TopAssister topAssister,
        List<GameRecord> games,
        List<PlayerRecord> players
) {

    public static TeamRecordDetailResponse of(TeamRecordResponse summary, List<GameRecord> games,
                                              List<PlayerRecord> players) {
        return new TeamRecordDetailResponse(
                summary.teamId(),
                summary.name(),
                summary.logoImageUrl(),
                summary.unit(),
                summary.sportType(),
                summary.record(),
                summary.recentResults(),
                summary.topScorer(),
                summary.topAssister(),
                games,
                players
        );
    }

    /**
     * result 는 종료되어 결과가 정해진 경기만 채우고, 예정이거나 진행 중인 경기는 null 이다.
     * opponent 는 상대 팀 행이 없는 경기에서 null 이다.
     */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record GameRecord(
            Long gameId,
            String gameName,
            LocalDateTime startTime,
            String state,
            Long leagueId,
            String leagueName,
            GameResult result,
            int score,
            int pkScore,
            Opponent opponent
    ) {
    }

    public record Opponent(
            Long teamId,
            String name,
            String logoImageUrl,
            int score,
            int pkScore
    ) {
    }

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record PlayerRecord(
            Long playerId,
            Long teamPlayerId,
            String name,
            Integer jerseyNumber,
            int goalCount,
            int assistCount
    ) {
    }
}
