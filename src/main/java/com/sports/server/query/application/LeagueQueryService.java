package com.sports.server.query.application;

import static java.util.stream.Collectors.toMap;

import com.sports.server.command.game.domain.Game;
import com.sports.server.command.game.domain.GameState;
import com.sports.server.command.game.domain.GameTeam;
import com.sports.server.command.league.domain.*;
import com.sports.server.command.member.domain.Member;
import com.sports.server.command.team.domain.Team;
import com.sports.server.command.team.domain.TeamPlayer;
import com.sports.server.command.team.domain.TeamPlayerRepository;
import com.sports.server.command.team.domain.TeamRepository;
import com.sports.server.common.application.EntityUtils;
import com.sports.server.common.exception.NotFoundException;
import com.sports.server.common.util.StudentNumber;

import com.sports.server.command.team.domain.PlayerGoalCountWithRank;
import com.sports.server.query.dto.PlayerAssistCountWithRank;
import com.sports.server.query.dto.request.LeagueQueryRequestDto;
import com.sports.server.query.dto.response.*;
import com.sports.server.query.dto.response.LeagueCheerTalkCountResponse;
import com.sports.server.query.dto.response.TopScorerResponse;
import com.sports.server.query.repository.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.sports.server.query.support.PlayerInfoProvider;
import com.sports.server.query.support.StudentNumberDisclosure;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class LeagueQueryService {

    private final LeagueQueryRepository leagueQueryRepository;
    private final TeamQueryDynamicRepositoryImpl teamDynamicRepository;
    private final GameQueryRepository gameQueryRepository;
    private final GameTeamQueryRepository gameTeamQueryRepository;
    private final CheerTalkQueryRepository cheerTalkQueryRepository;
    private final LeagueStatisticsQueryRepository leagueStatisticsQueryRepository;
    private final EntityUtils entityUtils;
    private final TeamPlayerRepository teamPlayerRepository;
    private final LeagueTeamQueryRepository leagueTeamQueryRepository;
    private final PlayerInfoProvider playerInfoProvider;
    private final LeagueTopScorerRepository leagueTopScorerRepository;
    private final TeamRepository teamRepository;

    public List<LeagueResponse> findLeagues(LeagueQueryRequestDto queryRequestDto) {
        List<League> leagues = leagueQueryRepository.findLeagues(queryRequestDto);
        if (leagues.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> leagueIds = leagues.stream().map(League::getId).toList();
        Map<Long, String> firstWinnerTeamsInfo = leagueStatisticsQueryRepository.findWinnerTeamInfoByLeagueIds(leagueIds).stream()
                .collect(Collectors.toMap(
                        LeagueWinnerInfo::leagueId,
                        LeagueWinnerInfo::winnerTeamName
                ));

        return leagues.stream().map(league -> {
            String winnerTeamName = firstWinnerTeamsInfo.get(league.getId());
            return new LeagueResponse(league, winnerTeamName);
        }).toList();
    }

    public LeagueRecentSummaryResponse findRecentSummary(Integer year, Long organizationId, SportType sportType,
                                                         Integer recordLimit, Integer topScorerLimit) {
        int safeRecordLimit = Math.max(recordLimit, 0);
        int safeTopScorerLimit = Math.max(topScorerLimit, 0);

        LocalDateTime now = LocalDateTime.now();
        int targetYear = getTargetYear(year, organizationId, sportType, now);
        LocalDateTime yearStart = LocalDateTime.of(targetYear, 1, 1, 0, 0);
        LocalDateTime yearEnd = yearStart.plusYears(1);

        List<LeagueRecentSummaryResponse.LeagueRecord> records = safeRecordLimit == 0
                ? Collections.emptyList()
                : leagueQueryRepository.findRecentFinishedLeagues(yearStart, yearEnd, now, organizationId, sportType, PageRequest.of(0, safeRecordLimit)).stream()
                .map(LeagueRecentRecordResult::toResponse)
                .toList();

        List<PlayerGoalCountWithRank> topScorerResults = safeTopScorerLimit == 0
                ? Collections.emptyList()
                : leagueTopScorerRepository.findTopPlayersByYearWithTotalGoals(targetYear, organizationId, sportType, PageRequest.of(0, safeTopScorerLimit));

        Map<Long, String> unitByPlayerId = getUnitByPlayerId(topScorerResults.stream()
                .map(PlayerGoalCountWithRank::playerId)
                .toList());

        List<LeagueRecentSummaryResponse.TopScorer> topScorers = topScorerResults.stream()
                .map(topScorer -> new LeagueRecentSummaryResponse.TopScorer(
                        topScorer.playerId(),
                        StudentNumber.extractAdmissionYear(topScorer.studentNumber()),
                        topScorer.rank().intValue(),
                        topScorer.playerName(),
                        unitByPlayerId.getOrDefault(topScorer.playerId(), ""),
                        topScorer.goalCount().intValue()
                ))
                .toList();

        return new LeagueRecentSummaryResponse(records, topScorers);
    }

    private int getTargetYear(Integer year, Long organizationId, SportType sportType, LocalDateTime now) {
        if (year != null) {
            return year;
        }
        return leagueQueryRepository.findRecentFinishedLeagueYears(now, organizationId, sportType, PageRequest.of(0, 1)).stream()
                .findFirst()
                .orElse(now.getYear());
    }

    private Map<Long, String> getUnitByPlayerId(List<Long> playerIds) {
        if (playerIds.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Long, TeamPlayer> latestTeamPlayerByPlayerId = teamPlayerRepository.findAllByPlayerIds(playerIds).stream()
                .collect(toMap(
                        teamPlayer -> teamPlayer.getPlayer().getId(),
                        Function.identity(),
                        (first, second) -> first.getId() > second.getId() ? first : second
                ));

        return latestTeamPlayerByPlayerId.entrySet().stream()
                .collect(toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().getTeam().getUnit().getName()
                ));
    }

    public List<LeagueTeamResponse> findTeamsByLeagueRound(Long leagueId, Integer round, Boolean thirdPlaceMatch) {
        League league = entityUtils.getEntity(leagueId, League.class);

        return teamDynamicRepository.findByLeagueAndRound(league, round, thirdPlaceMatch).stream()
                .map(leagueTeam -> new LeagueTeamResponse(leagueTeam.getTeam(), leagueTeam.getId()))
                .toList();
    }

    public LeagueDetailResponse findLeagueDetail(Long leagueId) {
        return leagueQueryRepository.findById(leagueId)
                .map(league -> LeagueDetailResponse.of(league, (int) teamDynamicRepository.countByLeague(league)))
                .orElseThrow(() -> new NotFoundException("존재하지 않는 리그입니다"));
    }

    public List<PlayerResponse> findPlayersByLeagueTeam(Long leagueTeamId, StudentNumberDisclosure disclosure) {
        LeagueTeam leagueTeam = entityUtils.getEntity(leagueTeamId, LeagueTeam.class);
        Team team = leagueTeam.getTeam();

        List<TeamPlayer> teamPlayers = teamPlayerRepository.findTeamPlayersWithPlayerByTeamId(team.getId());
        if (teamPlayers.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> playerIds = teamPlayers.stream().map(tp -> tp.getPlayer().getId()).toList();

        Map<Long, Integer> goalCountMap = playerInfoProvider.getPlayersTotalGoalInfo(playerIds);
        return teamPlayers.stream().map(teamPlayer -> {
            int totalGoals = goalCountMap.getOrDefault(teamPlayer.getPlayer().getId(), 0);
            return PlayerResponse.of(teamPlayer, totalGoals, disclosure.canReveal(teamPlayer.getPlayer()));
        }).toList();
    }

    public List<LeagueResponseWithInProgressGames> findLeaguesByManager(final Member member) {
        List<League> leagues = leagueQueryRepository.findByManager(member);
        Map<League, List<Game>> gamesForLeagues = getPlayingGamesOfLeagues(leagues);

        return leagues.stream()
                .map(league -> LeagueResponseWithInProgressGames.of(league, LeagueProgress.fromDate(LocalDateTime.now(), league).getDescription(), gamesForLeagues.get(league)))
                .toList();
    }

    private Map<League, List<Game>> getPlayingGamesOfLeagues(List<League> leagues) {
        if (leagues.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> leagueIds = leagues.stream().map(League::getId).toList();
        List<Game> games = gameQueryRepository.findPlayingGamesByLeagueIdsWithGameTeams(leagueIds);
        Map<Long, List<Game>> gamesByLeagueId = games.stream()
                .collect(Collectors.groupingBy(game -> game.getLeague().getId()));

        return leagues.stream()
                .collect(Collectors.toMap(
                        league -> league,
                        league -> gamesByLeagueId.getOrDefault(league.getId(), Collections.emptyList())
                ));
    }

    public LeagueResponseWithGames findLeagueAndGames(final Long leagueId) {
        League league = leagueQueryRepository.findByIdWithLeagueTeam(leagueId).orElseThrow(() -> new NotFoundException("존재하지 않는 리그입니다"));
        List<Game> games = gameQueryRepository.findByLeagueWithGameTeams(league);
        return LeagueResponseWithGames.of(league, games);
    }

    public LeagueCheerTalkCountResponse findCheerTalkCount(final Long leagueId) {
        entityUtils.getEntity(leagueId, League.class);
        long count = cheerTalkQueryRepository.countActiveCheerTalksByLeagueId(leagueId);
        return new LeagueCheerTalkCountResponse(count);
    }

    public List<LeagueResponseToManage> findLeaguesByManagerToManage(final Member manager) {
        List<League> leagues = leagueQueryRepository.findByManagerToManage(manager);

        return leagues.stream()
                .sorted(new LeagueProgressComparator(LocalDateTime.now())).map(LeagueResponseToManage::of)
                .toList();
    }

    public LeagueStatisticsResponse findLeagueStatistic(Long leagueId) {
        entityUtils.getEntity(leagueId, League.class);
        LeagueStatistics statistics = leagueStatisticsQueryRepository.findByLeagueId(leagueId).orElseThrow(() -> new NotFoundException("리그 통계 데이터가 아직 업데이트되지 않았습니다."));

        List<LeagueTeam> leagueTeams = leagueTeamQueryRepository.findByLeagueId(leagueId);
        Map<Long, LeagueTeam> leagueTeamsInfo = leagueTeams.stream().collect(Collectors.toMap(lt -> lt.getTeam().getId(), lt -> lt));
        Map<Long, LeagueTeam> leagueTeamById = leagueTeams.stream().collect(Collectors.toMap(LeagueTeam::getId, lt -> lt));

        // 응원 순위는 저장된 합계로 조회 시점에 계산한다(삭제된 팀 제외). 1위 팀 필드도 같은 순위에서 만든다
        List<LeagueTeamTally> tallies = leagueTeamQueryRepository.findTalliesByLeagueId(leagueId);
        List<LeagueTeamRanking.Ranked> cheerRanked = LeagueTeamRanking.rank(tallies, LeagueTeamTally::cheerCount);
        List<LeagueTeamRanking.Ranked> talkRanked = LeagueTeamRanking.rank(tallies, LeagueTeamTally::talkCount);

        return LeagueStatisticsResponse.builder()
                .firstWinnerTeam(createLeagueTeamResponseForWinner(statistics.getFirstWinnerTeam(), leagueTeamsInfo))
                .secondWinnerTeam(createLeagueTeamResponseForWinner(statistics.getSecondWinnerTeam(), leagueTeamsInfo))
                .mostCheeredTeam(LeagueTeamResponse.ofWithCheerCount(firstLeagueTeam(cheerRanked, leagueTeamById)))
                .mostCheerTalksTeam(LeagueTeamResponse.ofWithTotalTalkCount(firstLeagueTeam(talkRanked, leagueTeamById)))
                .cheerRanking(cheerRanked.stream().map(LeagueTeamRankingResponse::ofCheerCount).toList())
                .cheerTalksRanking(talkRanked.stream().map(LeagueTeamRankingResponse::ofCheerTalksCount).toList())
                .build();
    }

    private LeagueTeam firstLeagueTeam(List<LeagueTeamRanking.Ranked> ranked, Map<Long, LeagueTeam> leagueTeamById) {
        return ranked.stream()
                .findFirst()
                .map(first -> leagueTeamById.get(first.tally().leagueTeamId()))
                .orElse(null);
    }

    private LeagueTeamResponse createLeagueTeamResponseForWinner(Team team, Map<Long, LeagueTeam> leagueTeamsInfo) {
        if (team == null) {
            return null;
        }
        LeagueTeam leagueTeam = findLeagueTeamFor(team, leagueTeamsInfo);
        return new LeagueTeamResponse(team, leagueTeam.getId());
    }

    private LeagueTeam findLeagueTeamFor(Team team, Map<Long, LeagueTeam> leagueTeamsInfo) {
        if (team == null) {
            return null;
        }
        LeagueTeam leagueTeam = leagueTeamsInfo.get(team.getId());
        if (leagueTeam == null) {
            throw new NotFoundException("리그팀을 찾을 수 없습니다: " + team.getName());
        }
        return leagueTeam;
    }

    public List<TopScorerResponse> findTop20ScorersByLeagueId(Long leagueId) {
        if (isLeagueNotAlive(leagueId)) {
            return Collections.emptyList();
        }
        List<LeagueTopScorer> topScorers = leagueTopScorerRepository.findByLeagueId(leagueId);
        List<Long> teamIds = topScorers.stream()
                .map(LeagueTopScorer::getTeamId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        // 삭제된 팀은 찾아지지 않아 팀 정보가 비어 나간다
        Map<Long, Team> teamById = teamRepository.findAllById(teamIds).stream()
                .collect(toMap(Team::getId, Function.identity()));

        return topScorers.stream()
                .map(topScorer -> TopScorerResponse.of(topScorer, teamById.get(topScorer.getTeamId())))
                .toList();
    }

    public List<TopAssistResponse> findTop20AssistsByLeagueId(Long leagueId) {
        if (isLeagueNotAlive(leagueId)) {
            return Collections.emptyList();
        }
        List<PlayerAssistCountWithRank> topAssists = playerInfoProvider.getLeagueTopAssists(leagueId, 20);
        List<Long> playerIds = topAssists.stream().map(PlayerAssistCountWithRank::playerId).toList();
        Map<Long, Long> teamIdByPlayerId = playerInfoProvider.getLeagueAssistTeamIds(leagueId, playerIds);
        // 삭제된 팀은 찾아지지 않아 팀 정보가 비어 나간다
        Map<Long, Team> teamById = teamRepository.findAllById(teamIdByPlayerId.values().stream().distinct().toList())
                .stream()
                .collect(toMap(Team::getId, Function.identity()));

        return topAssists.stream()
                .map(assist -> TopAssistResponse.of(assist, teamById.get(teamIdByPlayerId.get(assist.playerId()))))
                .toList();
    }

    // 삭제된 대회는 @SQLRestriction 으로 조회되지 않는다
    private boolean isLeagueNotAlive(Long leagueId) {
        return leagueQueryRepository.findById(leagueId).isEmpty();
    }

    public List<TopScorerResponse> findTopScorersByYear(Integer year, Long organizationId, SportType sportType, Integer limit) {
        List<PlayerGoalCountWithRank> results = leagueTopScorerRepository.findTopPlayersByYearWithTotalGoals(year, organizationId, sportType, PageRequest.of(0, limit));

        return results.stream()
                .map(result -> TopScorerResponse.of(result.playerId(), result.studentNumber(), result.playerName(), result.goalCount().intValue(), result.rank().intValue()))
                .toList();
    }

    public List<RecentLeagueGamesResponse> findRecentLeaguesGames(Long organizationId, SportType sportType) {
        LocalDateTime now = LocalDateTime.now();
        LeaguesWithGames result = getRecentLeaguesWithGames(now, organizationId, sportType);
        if (result.leagues().isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, List<GameTeam>> teamsByGameId = getTeamsByGameId(result.games());
        Map<League, List<Game>> gamesByLeague = result.games().stream()
                .collect(Collectors.groupingBy(Game::getLeague));

        return result.leagues().stream()
                .map(league -> toRecentLeagueGamesResponse(
                        league,
                        gamesByLeague.getOrDefault(league, Collections.emptyList()),
                        teamsByGameId,
                        now
                ))
                .toList();
    }

    private record LeaguesWithGames(List<League> leagues, List<Game> games) {}

    private LeaguesWithGames getRecentLeaguesWithGames(LocalDateTime now, Long organizationId, SportType sportType) {
        List<League> leaguesInDateRange = leagueQueryRepository.findInProgressLeagues(now, organizationId, sportType);
        if (!leaguesInDateRange.isEmpty()) {
            List<Long> candidateLeagueIds = leaguesInDateRange.stream().map(League::getId).toList();
            List<Game> candidateGames = gameQueryRepository.findAllByLeagueIds(candidateLeagueIds);
            Map<Long, List<Game>> gamesByLeagueId = candidateGames.stream()
                    .collect(Collectors.groupingBy(game -> game.getLeague().getId()));

            List<League> inProgressLeagues = leaguesInDateRange.stream()
                    .filter(league -> isLeagueInProgress(gamesByLeagueId.getOrDefault(league.getId(), Collections.emptyList())))
                    .toList();

            if (!inProgressLeagues.isEmpty()) {
                Set<Long> inProgressLeagueIds = inProgressLeagues.stream()
                        .map(League::getId)
                        .collect(Collectors.toSet());
                List<Game> filteredGames = candidateGames.stream()
                        .filter(g -> inProgressLeagueIds.contains(g.getLeague().getId()))
                        .toList();
                return new LeaguesWithGames(inProgressLeagues, filteredGames);
            }
        }

        List<League> latestLeagues = leagueQueryRepository.findLeaguesByLatestStartAt(organizationId, sportType);
        if (latestLeagues.isEmpty()) {
            return new LeaguesWithGames(Collections.emptyList(), Collections.emptyList());
        }
        List<Long> latestLeagueIds = latestLeagues.stream().map(League::getId).toList();
        return new LeaguesWithGames(latestLeagues, gameQueryRepository.findAllByLeagueIds(latestLeagueIds));
    }

    private boolean isLeagueInProgress(List<Game> games) {
        boolean hasPlayingGame = games.stream()
                .anyMatch(game -> game.getState() == GameState.PLAYING);
        if (hasPlayingGame) {
            return true;
        }

        boolean finalFinished = games.stream()
                .filter(game -> game.getRound() == Round.FINAL)
                .anyMatch(game -> game.getState() == GameState.FINISHED);

        return !finalFinished;
    }

    private Map<Long, List<GameTeam>> getTeamsByGameId(List<Game> games) {
        if (games.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> gameIds = games.stream().map(Game::getId).toList();
        return gameTeamQueryRepository.findAllByGameIds(gameIds).stream()
                .collect(Collectors.groupingBy(gameTeam -> gameTeam.getGame().getId()));
    }

    private RecentLeagueGamesResponse toRecentLeagueGamesResponse(
            League league, List<Game> games, Map<Long, List<GameTeam>> teamsByGameId, LocalDateTime now) {
        String leagueProgress = LeagueProgress.fromDate(now, league).name();
        List<RecentLeagueGamesResponse.GameResponse> gameResponses = games.stream()
                .map(game -> new RecentLeagueGamesResponse.GameResponse(
                        game,
                        teamsByGameId.getOrDefault(game.getId(), Collections.emptyList())
                ))
                .toList();
        return RecentLeagueGamesResponse.of(league, leagueProgress, gameResponses);
    }
}
