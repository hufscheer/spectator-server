package com.sports.server.query.application;

import com.sports.server.command.game.domain.GameResult;
import com.sports.server.command.game.domain.GameState;
import com.sports.server.command.league.domain.SportType;
import com.sports.server.command.team.domain.Team;
import com.sports.server.command.team.domain.TeamPlayer;
import com.sports.server.common.application.EntityUtils;
import com.sports.server.query.dto.TeamGameRow;
import com.sports.server.query.dto.TeamPlayerStatCount;
import com.sports.server.query.dto.response.TeamRecordDetailResponse;
import com.sports.server.query.dto.response.TeamRecordDetailResponse.GameRecord;
import com.sports.server.query.dto.response.TeamRecordDetailResponse.Opponent;
import com.sports.server.query.dto.response.TeamRecordDetailResponse.PlayerRecord;
import com.sports.server.query.dto.response.TeamRecordResponse;
import com.sports.server.query.dto.response.TeamRecordResponse.RecentResult;
import com.sports.server.query.dto.response.TeamRecordResponse.TopAssister;
import com.sports.server.query.dto.response.TeamRecordResponse.TopScorer;
import com.sports.server.query.repository.GameQueryRepository;
import com.sports.server.query.repository.TeamQueryRepository;
import com.sports.server.query.repository.TimelineQueryRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 팀 탭 기록. 저장 테이블 없이 조회할 때 계산해, 결과나 타임라인이 고쳐지면 바로 반영된다.
 * 대회 구분 없이 그 팀이 참가한 모든 경기를 합치고, 삭제된 대회의 경기는 뺀다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamRecordQueryService {

    private static final int RECENT_RESULTS_LIMIT = 5;
    private static final Set<GameResult> DECIDED_RESULTS = EnumSet.of(GameResult.WIN, GameResult.DRAW, GameResult.LOSE);
    private static final int WIN_POINTS = 3;
    private static final int DRAW_POINTS = 1;

    private static final Comparator<Participation> NEWEST_FIRST = Comparator
            .comparing((Participation p) -> p.own().startTime(), Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(p -> p.own().gameId(), Comparator.reverseOrder());

    // 많이 기록한 순, 같으면 이름 가나다순, 동명이인은 선수 id 순
    private static final Comparator<TeamPlayerStatCount> LEADER_ORDER = Comparator
            .comparing(TeamPlayerStatCount::count, Comparator.reverseOrder())
            .thenComparing(TeamPlayerStatCount::playerName, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(TeamPlayerStatCount::playerId);

    private final EntityUtils entityUtils;
    private final TeamQueryService teamQueryService;
    private final GameQueryRepository gameQueryRepository;
    private final TimelineQueryRepository timelineQueryRepository;
    private final TeamQueryRepository teamQueryRepository;

    public List<TeamRecordResponse> getTeamRecords(final List<String> units, final SportType sportType,
                                                   final Long organizationId) {
        List<Team> teams = teamQueryService.findTeamsByUnits(units, sportType, organizationId);
        if (teams.isEmpty()) {
            return Collections.emptyList();
        }
        TeamRecordSource source = loadSource(teams.stream().map(Team::getId).toList());
        return teams.stream()
                .map(team -> toSummary(team, source))
                .toList();
    }

    public TeamRecordDetailResponse getTeamRecordDetail(final Long teamId) {
        Team team = entityUtils.getEntity(teamId, Team.class);
        TeamRecordSource source = loadSource(List.of(teamId));
        return TeamRecordDetailResponse.of(
                toSummary(team, source),
                toGameRecords(teamId, source),
                toPlayerRecords(teamId, source)
        );
    }

    private TeamRecordSource loadSource(final List<Long> teamIds) {
        Map<Long, List<TeamGameRow>> rowsByGameId = gameQueryRepository.findTeamGameRowsByTeamIds(teamIds).stream()
                .collect(Collectors.groupingBy(TeamGameRow::gameId));
        Map<Long, List<Participation>> participationsByTeamId = toParticipationsByTeamId(rowsByGameId);
        Map<Long, List<TeamPlayerStatCount>> goalsByTeamId = timelineQueryRepository
                .countFinishedGoalsByTeamAndPlayer(teamIds).stream()
                .collect(Collectors.groupingBy(TeamPlayerStatCount::teamId));
        Map<Long, List<TeamPlayerStatCount>> assistsByTeamId = timelineQueryRepository
                .countFinishedAssistsByTeamAndPlayer(teamIds).stream()
                .collect(Collectors.groupingBy(TeamPlayerStatCount::teamId));
        return new TeamRecordSource(participationsByTeamId, goalsByTeamId, assistsByTeamId);
    }

    // 경기 행을 한 번만 돌며 팀마다 참가 목록을 만든다. 한 경기의 행은 많아야 둘이다
    private Map<Long, List<Participation>> toParticipationsByTeamId(final Map<Long, List<TeamGameRow>> rowsByGameId) {
        Map<Long, List<Participation>> participationsByTeamId = new HashMap<>();
        rowsByGameId.values().forEach(rows -> rows.forEach(own ->
                participationsByTeamId.computeIfAbsent(own.teamId(), teamId -> new ArrayList<>())
                        .add(new Participation(own, opponentOf(own, rows)))));
        return participationsByTeamId;
    }

    private static TeamGameRow opponentOf(final TeamGameRow own, final List<TeamGameRow> rows) {
        return rows.stream()
                .filter(row -> !row.gameTeamId().equals(own.gameTeamId()))
                .min(Comparator.comparing(TeamGameRow::gameTeamId))
                .orElse(null);
    }

    private TeamRecordResponse toSummary(final Team team, final TeamRecordSource source) {
        List<Participation> decided = source.participationsOf(team.getId()).stream()
                .filter(Participation::isDecided)
                .sorted(NEWEST_FIRST)
                .toList();

        List<RecentResult> recentResults = decided.stream()
                .limit(RECENT_RESULTS_LIMIT)
                .map(p -> new RecentResult(p.own().gameId(), p.own().result()))
                .toList();

        TopScorer topScorer = leader(source.goalsByTeamId(), team.getId())
                .map(s -> new TopScorer(s.playerId(), s.playerName(), s.count().intValue()))
                .orElse(null);
        TopAssister topAssister = leader(source.assistsByTeamId(), team.getId())
                .map(s -> new TopAssister(s.playerId(), s.playerName(), s.count().intValue()))
                .orElse(null);

        return TeamRecordResponse.of(team, toRecord(team, decided), recentResults, topScorer, topAssister);
    }

    private TeamRecordResponse.Record toRecord(final Team team, final List<Participation> decided) {
        int win = countResult(decided, GameResult.WIN);
        int draw = countResult(decided, GameResult.DRAW);
        int lose = countResult(decided, GameResult.LOSE);
        // 득점과 실점은 정규 점수만 센다(승부차기 pkScore 제외)
        int goalsFor = decided.stream().mapToInt(p -> p.own().score()).sum();
        int goalsAgainst = decided.stream().mapToInt(Participation::opponentScore).sum();
        // 승점은 축구만 준다. 농구는 승패만 본다
        Integer points = team.getSportType() == SportType.SOCCER ? win * WIN_POINTS + draw * DRAW_POINTS : null;
        return new TeamRecordResponse.Record(
                decided.size(), win, draw, lose, points, goalsFor, goalsAgainst, goalsFor - goalsAgainst);
    }

    private int countResult(final List<Participation> decided, final GameResult result) {
        return (int) decided.stream().filter(p -> p.own().result() == result).count();
    }

    private Optional<TeamPlayerStatCount> leader(final Map<Long, List<TeamPlayerStatCount>> statsByTeamId,
                                                           final Long teamId) {
        return statsByTeamId.getOrDefault(teamId, Collections.emptyList()).stream()
                .filter(s -> s.count() != null && s.count() > 0)
                .min(LEADER_ORDER);
    }

    private List<GameRecord> toGameRecords(final Long teamId, final TeamRecordSource source) {
        List<Participation> participations = source.participationsOf(teamId).stream()
                .sorted(NEWEST_FIRST)
                .toList();

        Set<Long> opponentTeamIds = participations.stream()
                .map(Participation::opponent)
                .filter(Objects::nonNull)
                .map(TeamGameRow::teamId)
                .collect(Collectors.toSet());
        Map<Long, Team> opponentTeams = opponentTeamIds.isEmpty()
                ? Collections.emptyMap()
                : teamQueryRepository.findAllByIdsIncludingDeleted(opponentTeamIds).stream()
                        .collect(Collectors.toMap(Team::getId, Function.identity()));

        return participations.stream()
                .map(p -> toGameRecord(p, opponentTeams))
                .toList();
    }

    private GameRecord toGameRecord(final Participation participation, final Map<Long, Team> opponentTeams) {
        TeamGameRow own = participation.own();
        TeamGameRow opponentRow = participation.opponent();
        Opponent opponent = null;
        if (opponentRow != null) {
            Team opponentTeam = opponentTeams.get(opponentRow.teamId());
            opponent = new Opponent(
                    opponentRow.teamId(),
                    opponentTeam == null ? null : opponentTeam.getName(),
                    opponentTeam == null ? null : opponentTeam.getLogoImageUrl(),
                    opponentRow.score(),
                    opponentRow.pkScore()
            );
        }
        return new GameRecord(
                own.gameId(),
                own.gameName(),
                own.startTime(),
                own.state().name(),
                own.leagueId(),
                own.leagueName(),
                participation.isDecided() ? own.result() : null,
                own.score(),
                own.pkScore(),
                opponent
        );
    }

    private List<PlayerRecord> toPlayerRecords(final Long teamId, final TeamRecordSource source) {
        Map<Long, Long> goals = countsByPlayer(source.goalsByTeamId(), teamId);
        Map<Long, Long> assists = countsByPlayer(source.assistsByTeamId(), teamId);

        return teamQueryRepository.findTeamPlayersByTeamId(teamId).stream()
                .sorted(Comparator
                        .comparing(TeamPlayer::getJerseyNumber, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(tp -> tp.getPlayer().getName(), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(tp -> tp.getPlayer().getId()))
                .map(tp -> new PlayerRecord(
                        tp.getPlayer().getId(),
                        tp.getId(),
                        tp.getPlayer().getName(),
                        tp.getJerseyNumber(),
                        goals.getOrDefault(tp.getPlayer().getId(), 0L).intValue(),
                        assists.getOrDefault(tp.getPlayer().getId(), 0L).intValue()
                ))
                .toList();
    }

    private Map<Long, Long> countsByPlayer(final Map<Long, List<TeamPlayerStatCount>> statsByTeamId,
                                           final Long teamId) {
        return statsByTeamId.getOrDefault(teamId, Collections.emptyList()).stream()
                .collect(Collectors.toMap(TeamPlayerStatCount::playerId, TeamPlayerStatCount::count, Long::sum));
    }

    private record TeamRecordSource(
            Map<Long, List<Participation>> participationsByTeamId,
            Map<Long, List<TeamPlayerStatCount>> goalsByTeamId,
            Map<Long, List<TeamPlayerStatCount>> assistsByTeamId
    ) {

        List<Participation> participationsOf(final Long teamId) {
            return participationsByTeamId.getOrDefault(teamId, Collections.emptyList());
        }
    }

    private record Participation(TeamGameRow own, TeamGameRow opponent) {

        // 종료되어 결과(승, 무, 패)가 정해진 경기. 팀이 둘이 아닌 경기는 종료돼도 결과가 없어 빠진다.
        // 득점과 도움 집계 쿼리(TimelineQueryRepository.DECIDED_RESULTS)와 같은 기준이다
        boolean isDecided() {
            return own.state() == GameState.FINISHED && DECIDED_RESULTS.contains(own.result());
        }

        int opponentScore() {
            return opponent == null ? 0 : opponent.score();
        }
    }
}
