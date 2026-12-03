package com.sports.server.command.team.application;

import com.sports.server.command.game.domain.GameState;
import com.sports.server.command.game.domain.LineupPlayer;
import com.sports.server.command.game.domain.LineupPlayerRepository;
import com.sports.server.command.member.domain.Member;
import com.sports.server.command.player.domain.Player;
import com.sports.server.command.player.domain.PlayerRepository;
import com.sports.server.command.player.exception.PlayerErrorMessages;
import com.sports.server.command.team.domain.*;
import com.sports.server.command.team.dto.TeamRequest;
import com.sports.server.command.team.exception.TeamErrorMessages;
import com.sports.server.common.application.EntityUtils;
import com.sports.server.common.application.OrganizationAccessValidator;
import com.sports.server.common.application.S3Service;
import com.sports.server.common.exception.BadRequestException;
import com.sports.server.common.exception.CustomException;
import com.sports.server.common.exception.NotFoundException;
import com.sports.server.common.util.LogoImageNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class TeamService {

    @Value("${image.origin-prefix}")
    private String originPrefix;

    @Value("${image.replaced-prefix}")
    private String replacePrefix;

    private final TeamRepository teamRepository;
    private final TeamPlayerRepository teamPlayerRepository;
    private final LineupPlayerRepository lineupPlayerRepository;
    private final PlayerRepository playerRepository;
    private final UnitRepository unitRepository;
    private final EntityUtils entityUtils;
    private final S3Service s3Service;
    private final ApplicationEventPublisher eventPublisher;
    private final OrganizationAccessValidator organizationAccessValidator;

    public void register(final Member member, final TeamRequest.Register request) {
        String imgUrl = changeLogoImageUrlToBeSaved(request.logoImageUrl());
        s3Service.doesFileExist(extractS3Key(request.logoImageUrl()));

        Unit unit = findUnit(request.unit(), member.getOrganization().getId());
        Team team = request.toEntity(imgUrl, unit);
        teamRepository.save(team);
        eventPublisher.publishEvent(new LogoImageNormalizationRequestedEvent(request.logoImageUrl()));

        if (request.teamPlayers() != null && !request.teamPlayers().isEmpty()) {
            addPlayersToTeam(member, team.getId(), request.teamPlayers());
        }
    }

    public Long registerAndReturnId(final Member member, final TeamRequest.Register request) {
        String imgUrl = changeLogoImageUrlToBeSaved(request.logoImageUrl());
        s3Service.doesFileExist(extractS3Key(request.logoImageUrl()));

        Unit unit = findUnit(request.unit(), member.getOrganization().getId());
        Team team = request.toEntity(imgUrl, unit);
        teamRepository.save(team);
        eventPublisher.publishEvent(new LogoImageNormalizationRequestedEvent(request.logoImageUrl()));
        return team.getId();
    }

    public void update(final Member member, final TeamRequest.Update request, final Long teamId) {
        Team team = entityUtils.getEntity(teamId, Team.class);
        organizationAccessValidator.checkTeam(team, member);

        Unit unit = Optional.ofNullable(request.unit())
                .map(unitName -> findUnit(unitName, team.getUnit().getOrganization().getId()))
                .orElse(null);
        String resolvedLogoUrl = resolveLogoImageUrl(request.logoImageUrl(), team);
        team.update(request.name(), resolvedLogoUrl, unit, request.teamColor());
        if (resolvedLogoUrl != null) {
            eventPublisher.publishEvent(new LogoImageNormalizationRequestedEvent(request.logoImageUrl()));
        }

        if (request.teamPlayers() != null) {
            upsertPlayersToTeam(member, team, request.teamPlayers());
        }
    }

    public void delete(final Member member, final Long teamId) {
        Team team = entityUtils.getEntity(teamId, Team.class);
        organizationAccessValidator.checkTeam(team, member);
        teamRepository.delete(team);
    }

    public void addPlayersToTeam(final Member member, final Long teamId, final List<TeamRequest.TeamPlayerRegister> request) {
        Team team = entityUtils.getEntity(teamId, Team.class);
        organizationAccessValidator.checkTeam(team, member);

        List<Player> players = fetchAndValidatePlayers(request);
        validatePlayersOrganization(players, member);
        Map<Long, TeamRequest.TeamPlayerRegister> requests = buildRequestMap(request);

        List<TeamPlayer> newTeamPlayers = players.stream()
                .map(player -> {
                    TeamRequest.TeamPlayerRegister playerRequest = requests.get(player.getId());
                    return team.addPlayer(player, playerRequest.jerseyNumber());
                })
                .toList();

        teamPlayerRepository.saveAll(newTeamPlayers);
    }

    public void deleteTeamPlayer(final Member member, final Long teamPlayerId) {
        TeamPlayer teamPlayer = entityUtils.getEntity(teamPlayerId, TeamPlayer.class);
        Team team = teamPlayer.getTeam();
        organizationAccessValidator.checkTeam(team, member);

        Player player = teamPlayer.getPlayer();
        team.removeTeamPlayer(player);
        teamPlayerRepository.delete(teamPlayer);
    }

    public void deleteLogoImage(final Member member, Long teamId) {
        Team team = entityUtils.getEntity(teamId, Team.class);
        organizationAccessValidator.checkTeam(team, member);
        team.deleteLogoImageUrl();
        // registerEvent 로 담은 이벤트는 save 때 발행된다
        teamRepository.save(team);
    }

    private void upsertPlayersToTeam(Member member, Team team, List<TeamRequest.TeamPlayerRegister> request) {
        List<Player> players = fetchAndValidatePlayers(request);
        validatePlayersOrganization(players, member);
        Map<Long, TeamRequest.TeamPlayerRegister> requests = buildRequestMap(request);
        Map<Long, TeamPlayer> existingTeamPlayersMap = buildExistingTeamPlayerMap(team.getId());

        updateExistingPlayers(players, requests, existingTeamPlayersMap);
        syncScheduledLineupJerseyNumbers(team, players, existingTeamPlayersMap);

        List<TeamPlayer> newTeamPlayers = createNewTeamPlayers(team, players, requests, existingTeamPlayersMap);
        if (!newTeamPlayers.isEmpty()) {
            teamPlayerRepository.saveAll(newTeamPlayers);
        }
    }

    private List<Player> fetchAndValidatePlayers(List<TeamRequest.TeamPlayerRegister> request) {
        List<Long> playerIds = request.stream().map(TeamRequest.TeamPlayerRegister::playerId).toList();
        List<Player> players = playerRepository.findAllById(playerIds);
        validateExistence(players, playerIds);
        return players;
    }

    private Map<Long, TeamPlayer> buildExistingTeamPlayerMap(Long teamId) {
        return teamPlayerRepository.findTeamPlayersWithPlayerByTeamId(teamId)
                .stream()
                .collect(Collectors.toMap(tp -> tp.getPlayer().getId(), Function.identity()));
    }

    private void updateExistingPlayers(List<Player> players, Map<Long, TeamRequest.TeamPlayerRegister> requests,
                                        Map<Long, TeamPlayer> existingTeamPlayersMap) {
        players.stream()
                .filter(player -> existingTeamPlayersMap.containsKey(player.getId()))
                .forEach(player -> {
                    TeamRequest.TeamPlayerRegister playerRequest = requests.get(player.getId());
                    TeamPlayer teamPlayer = existingTeamPlayersMap.get(player.getId());
                    teamPlayer.updateJerseyNumber(playerRequest.jerseyNumber());
                });
    }

    /**
     * 라인업은 등록할 때 팀 등번호를 복사해 둔다. 아직 시작하지 않은 경기만 바뀐 번호를 따라가고,
     * 진행 중이거나 끝난 경기는 그 경기 때의 번호를 그대로 둔다.
     */
    private void syncScheduledLineupJerseyNumbers(Team team, List<Player> players,
                                                  Map<Long, TeamPlayer> existingTeamPlayersMap) {
        List<Long> playerIds = players.stream()
                .map(Player::getId)
                .filter(existingTeamPlayersMap::containsKey)
                .toList();
        if (playerIds.isEmpty()) {
            return;
        }
        List<LineupPlayer> lineupPlayers = lineupPlayerRepository.findAllByTeamAndPlayersInGameState(
                team.getId(), playerIds, GameState.SCHEDULED);
        lineupPlayers.forEach(lineupPlayer -> lineupPlayer.updateJerseyNumber(
                existingTeamPlayersMap.get(lineupPlayer.getPlayer().getId()).getJerseyNumber()));
    }

    private List<TeamPlayer> createNewTeamPlayers(Team team, List<Player> players,
                                                   Map<Long, TeamRequest.TeamPlayerRegister> requests,
                                                   Map<Long, TeamPlayer> existingTeamPlayersMap) {
        return players.stream()
                .filter(player -> !existingTeamPlayersMap.containsKey(player.getId()))
                .map(player -> {
                    TeamRequest.TeamPlayerRegister playerRequest = requests.get(player.getId());
                    return TeamPlayer.of(team, player, playerRequest.jerseyNumber());
                })
                .toList();
    }

    private static void validateExistence(List<Player> players, List<Long> playerIds) {
        if (players.size() != new HashSet<>(playerIds).size()) {
            throw new NotFoundException(PlayerErrorMessages.PLAYER_NOT_EXIST_EXCEPTION);
        }
    }

    private void validatePlayersOrganization(List<Player> players, Member member) {
        players.forEach(player -> organizationAccessValidator.checkPlayer(player, member));
    }

    private Map<Long, TeamRequest.TeamPlayerRegister> buildRequestMap(
            List<TeamRequest.TeamPlayerRegister> request) {
        return request.stream()
                .collect(Collectors.toMap(
                        TeamRequest.TeamPlayerRegister::playerId,
                        Function.identity()
                ));
    }

    private String resolveLogoImageUrl(String requestLogoImageUrl, Team team) {
        if (requestLogoImageUrl == null || requestLogoImageUrl.equals(team.getLogoImageUrl())) {
            return null;
        }
        String convertedUrl = changeLogoImageUrlToBeSaved(requestLogoImageUrl);
        if (convertedUrl.equals(team.getLogoImageUrl()) || isNormalizedVersionOf(convertedUrl, team.getLogoImageUrl())) {
            return null;
        }
        return convertedUrl;
    }

    /**
     * 정규화가 끝나면 팀 로고는 새 키({@code normalized/...})로 바뀌고 원본은 지워진다. 화면이 업로드 직후 받은
     * 원본 주소를 다시 보내도 같은 로고이니 바꾸지 않는다. 바꾸면 지워진 원본을 가리키게 된다.
     */
    private boolean isNormalizedVersionOf(String requestedUrl, String currentUrl) {
        if (currentUrl == null || !requestedUrl.startsWith(replacePrefix)) {
            return false;
        }
        String requestedKey = requestedUrl.substring(replacePrefix.length());
        return currentUrl.equals(replacePrefix + LogoImageNormalizer.normalizedKeyOf(requestedKey));
    }

    private Unit findUnit(String unitName, Long organizationId) {
        return unitRepository.findByNameAndOrganizationId(unitName, organizationId)
                .orElseThrow(() -> new NotFoundException(TeamErrorMessages.UNIT_NOT_FOUND_EXCEPTION));
    }

    private String changeLogoImageUrlToBeSaved(String logoImageUrl) {
        if (!logoImageUrl.startsWith(originPrefix)) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "잘못된 이미지 url 입니다.");
        }
        return replacePrefix + logoImageUrl.substring(originPrefix.length());
    }

    private String extractS3Key(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        if (url.startsWith(originPrefix)) {
            return url.substring(originPrefix.length());
        }
        if (url.startsWith(replacePrefix)) {
            return url.substring(replacePrefix.length());
        }
        return null;
    }
}
