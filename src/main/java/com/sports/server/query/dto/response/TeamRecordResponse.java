package com.sports.server.query.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sports.server.command.game.domain.GameResult;
import com.sports.server.command.team.domain.Team;
import java.util.List;

/**
 * 팀 탭 미리보기. 종료되어 결과가 정해진 경기만 센다.
 * 기록이 없으면 topScorer, topAssister 는 null, 농구는 points 가 null 이다(키를 빼지 않는다).
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record TeamRecordResponse(
        Long teamId,
        String name,
        String logoImageUrl,
        String unit,
        String sportType,
        Record record,
        List<RecentResult> recentResults,
        TopScorer topScorer,
        TopAssister topAssister
) {

    public static TeamRecordResponse of(Team team, Record record, List<RecentResult> recentResults,
                                        TopScorer topScorer, TopAssister topAssister) {
        return new TeamRecordResponse(
                team.getId(),
                team.getName(),
                team.getLogoImageUrl(),
                team.getUnit().getName(),
                team.getSportType().name(),
                record,
                recentResults,
                topScorer,
                topAssister
        );
    }

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record Record(
            int gameCount,
            int winCount,
            int drawCount,
            int loseCount,
            Integer points,
            int goalsFor,
            int goalsAgainst,
            int goalDifference
    ) {
    }

    public record RecentResult(
            Long gameId,
            GameResult result
    ) {
    }

    public record TopScorer(
            Long playerId,
            String playerName,
            int goalCount
    ) {
    }

    public record TopAssister(
            Long playerId,
            String playerName,
            int assistCount
    ) {
    }
}
