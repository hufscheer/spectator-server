package com.sports.server.query.presentation;

import com.sports.server.command.league.domain.SportType;
import com.sports.server.command.member.domain.Member;
import com.sports.server.query.dto.response.*;
import com.sports.server.query.dto.response.LeagueCheerTalkCountResponse;
import com.sports.server.query.dto.response.LeagueResponseWithGames.GameDetail;
import com.sports.server.query.dto.response.LeagueResponseWithGames.GameDetail.GameTeam;
import com.sports.server.query.dto.response.LeagueResponseWithInProgressGames.GameDetailResponse;
import com.sports.server.query.dto.response.LeagueResponseWithInProgressGames.GameDetailResponse.GameTeamResponse;
import com.sports.server.support.DocumentationTest;
import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import org.springframework.http.MediaType;
import static org.springframework.restdocs.cookies.CookieDocumentation.cookieWithName;
import static org.springframework.restdocs.cookies.CookieDocumentation.requestCookies;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import org.springframework.restdocs.payload.JsonFieldType;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.pathParameters;
import static org.springframework.restdocs.request.RequestDocumentation.queryParameters;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class LeagueQueryControllerTest extends DocumentationTest {

    @Test
    void 리그의_대진표를_조회한다() throws Exception {
        // given
        Long leagueId = 1L;
        BracketResponse response = new BracketResponse(4, List.of(
                new BracketResponse.RoundResponse(4, List.of(
                        new BracketResponse.MatchResponse(1L, 1,
                                new BracketResponse.TeamResponse(1L, "경영 야생마", "https://example.com/logos/1.png"),
                                new BracketResponse.TeamResponse(2L, "서어 뻬데뻬", "https://example.com/logos/2.png"),
                                10L, "FINISHED", LocalDateTime.of(2025, 8, 5, 18, 0), 1L),
                        new BracketResponse.MatchResponse(2L, 2,
                                new BracketResponse.TeamResponse(3L, "미컴 축구생각", "https://example.com/logos/3.png"),
                                new BracketResponse.TeamResponse(4L, "체육 파이터", "https://example.com/logos/4.png"),
                                11L, "FINISHED", LocalDateTime.of(2025, 8, 5, 20, 0), 3L)
                )),
                new BracketResponse.RoundResponse(2, List.of(
                        new BracketResponse.MatchResponse(3L, 1,
                                new BracketResponse.TeamResponse(1L, "경영 야생마", "https://example.com/logos/1.png"),
                                new BracketResponse.TeamResponse(3L, "미컴 축구생각", "https://example.com/logos/3.png"),
                                null, null, null, null)
                ))
        ), new BracketResponse.MatchResponse(4L, 1,
                new BracketResponse.TeamResponse(2L, "서어 뻬데뻬", "https://example.com/logos/2.png"),
                new BracketResponse.TeamResponse(4L, "체육 파이터", "https://example.com/logos/4.png"),
                null, null, null, null));

        given(bracketQueryService.findBracketByLeagueId(any()))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/bracket", leagueId)
                .contentType(MediaType.APPLICATION_JSON)
        );

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("대진표를 조회할 리그의 ID")
                        ),
                        responseFields(
                                fieldWithPath("size").type(JsonFieldType.NUMBER)
                                        .description("대진표 크기 (1라운드 팀 슬롯 수)"),
                                fieldWithPath("rounds").type(JsonFieldType.ARRAY)
                                        .description("라운드 목록 (1라운드 → 결승 순)"),
                                fieldWithPath("rounds[].round").type(JsonFieldType.NUMBER)
                                        .description("라운드 숫자 (결승 2, 4강 4, 8강 8, 16강 16)"),
                                fieldWithPath("rounds[].matches").type(JsonFieldType.ARRAY)
                                        .description("라운드의 매치 목록"),
                                fieldWithPath("rounds[].matches[].id").type(JsonFieldType.NUMBER)
                                        .description("매치 ID"),
                                fieldWithPath("rounds[].matches[].matchNumber").type(JsonFieldType.NUMBER)
                                        .description("라운드 내 매치 순번 (1부터 시작)"),
                                fieldWithPath("rounds[].matches[].team1").type(JsonFieldType.OBJECT)
                                        .description("첫 번째 팀. 미확정이면 null").optional(),
                                fieldWithPath("rounds[].matches[].team1.teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 ID").optional(),
                                fieldWithPath("rounds[].matches[].team1.name").type(JsonFieldType.STRING)
                                        .description("팀 이름").optional(),
                                fieldWithPath("rounds[].matches[].team1.logoImageUrl").type(JsonFieldType.STRING)
                                        .description("팀 로고 이미지 URL").optional(),
                                fieldWithPath("rounds[].matches[].team2").type(JsonFieldType.OBJECT)
                                        .description("두 번째 팀. 미확정이거나 부전승이면 null").optional(),
                                fieldWithPath("rounds[].matches[].team2.teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 ID").optional(),
                                fieldWithPath("rounds[].matches[].team2.name").type(JsonFieldType.STRING)
                                        .description("팀 이름").optional(),
                                fieldWithPath("rounds[].matches[].team2.logoImageUrl").type(JsonFieldType.STRING)
                                        .description("팀 로고 이미지 URL").optional(),
                                fieldWithPath("rounds[].matches[].gameId").type(JsonFieldType.NUMBER)
                                        .description("연결된 경기 ID. 아직 경기가 없으면 null").optional(),
                                fieldWithPath("rounds[].matches[].gameState").type(JsonFieldType.STRING)
                                        .description("연결된 경기 상태 (SCHEDULED, PLAYING, FINISHED)").optional(),
                                fieldWithPath("rounds[].matches[].gameStartTime").type(JsonFieldType.STRING)
                                        .description("연결된 경기 시작 시간").optional(),
                                fieldWithPath("rounds[].matches[].winnerTeamId").type(JsonFieldType.NUMBER)
                                        .description("매치 승자(다음 라운드 진출팀)의 팀 ID. 부전승 포함, 미확정이면 null").optional(),
                                fieldWithPath("thirdPlaceMatch").type(JsonFieldType.OBJECT)
                                        .description("3·4위전 매치. 대회가 3·4위전을 진행하지 않으면 null. "
                                                + "rounds 배열에는 포함되지 않는다").optional(),
                                fieldWithPath("thirdPlaceMatch.id").type(JsonFieldType.NUMBER)
                                        .description("매치 ID").optional(),
                                fieldWithPath("thirdPlaceMatch.matchNumber").type(JsonFieldType.NUMBER)
                                        .description("매치 순번 (3·4위전은 항상 1)").optional(),
                                fieldWithPath("thirdPlaceMatch.team1").type(JsonFieldType.OBJECT)
                                        .description("준결승 1경기 패배팀. 미확정이면 null").optional(),
                                fieldWithPath("thirdPlaceMatch.team1.teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 ID").optional(),
                                fieldWithPath("thirdPlaceMatch.team1.name").type(JsonFieldType.STRING)
                                        .description("팀 이름").optional(),
                                fieldWithPath("thirdPlaceMatch.team1.logoImageUrl").type(JsonFieldType.STRING)
                                        .description("팀 로고 이미지 URL").optional(),
                                fieldWithPath("thirdPlaceMatch.team2").type(JsonFieldType.OBJECT)
                                        .description("준결승 2경기 패배팀. 미확정이면 null").optional(),
                                fieldWithPath("thirdPlaceMatch.team2.teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 ID").optional(),
                                fieldWithPath("thirdPlaceMatch.team2.name").type(JsonFieldType.STRING)
                                        .description("팀 이름").optional(),
                                fieldWithPath("thirdPlaceMatch.team2.logoImageUrl").type(JsonFieldType.STRING)
                                        .description("팀 로고 이미지 URL").optional(),
                                fieldWithPath("thirdPlaceMatch.gameId").type(JsonFieldType.NUMBER)
                                        .description("연결된 경기 ID. 아직 경기가 없으면 null").optional(),
                                fieldWithPath("thirdPlaceMatch.gameState").type(JsonFieldType.STRING)
                                        .description("연결된 경기 상태 (SCHEDULED, PLAYING, FINISHED)").optional(),
                                fieldWithPath("thirdPlaceMatch.gameStartTime").type(JsonFieldType.STRING)
                                        .description("연결된 경기 시작 시간").optional(),
                                fieldWithPath("thirdPlaceMatch.winnerTeamId").type(JsonFieldType.NUMBER)
                                        .description("3위 팀 ID. 경기가 끝나지 않았으면 null").optional()
                        )
                ));
    }

    @Test
    void 리그_전체를_조회한다() throws Exception {

        // given
        List<LeagueResponse> responses = List.of(
                new LeagueResponse(1L, "2025 외대 월드컵", 16, 2, "종료", "정치외교학과 DPS", "SOCCER"),
                new LeagueResponse(2L, "2025 트로이카", 100, 100, "진행 중", null, "SOCCER"),
                new LeagueResponse(3L, "2025 삼건물대회", 16, 2, "종료", "경영대학 야생마", "SOCCER"),
                new LeagueResponse(4L, "2100 화성 월드컵", 8, 8, "시작전", null, "BASKETBALL")
        );

        given(leagueQueryService.findLeagues(any()))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues")
                .queryParam("year", String.valueOf(2025))
                .queryParam("leagueProgress", "FINISHED")
                .contentType(MediaType.APPLICATION_JSON)
        );

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("year").description("리그의 연도 (선택사항, 미입력시 전체 연도)").optional(),
                                parameterWithName("leagueProgress").description("리그의 진행 상태 (선택사항, BEFORE_START, IN_PROGRESS, FINISHED)").optional(),
                                parameterWithName("sportType").description("종목 필터 (선택사항, SOCCER, BASKETBALL)").optional(),
                                parameterWithName("organizationId").description("조직 ID 필터 (선택사항, 학교 등)").optional()
                        ),
                        responseFields(
                                fieldWithPath("[].leagueId").type(JsonFieldType.NUMBER).description("리그의 ID"),
                                fieldWithPath("[].name").type(JsonFieldType.STRING).description("리그의 이름"),
                                fieldWithPath("[].maxRound").type(JsonFieldType.NUMBER).description("리그의 최대 라운드"),
                                fieldWithPath("[].inProgressRound").type(JsonFieldType.NUMBER).description("현재 진행 중인 라운드"),
                                fieldWithPath("[].leagueProgress").type(JsonFieldType.STRING).description("현재 대회 진행 상태"),
                                fieldWithPath("[].winnerTeamName").type(JsonFieldType.STRING).description("대회의 우승팀 이름").optional(),
                                fieldWithPath("[].sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)")
                        )
                ));
    }

    @Test
    void 리그의_모든_리그팀을_라운드별로_조회한다() throws Exception {

        // given
        Long leagueId = 1L;

        List<LeagueTeamResponse> responses = List.of(
                new LeagueTeamResponse(1L, 10L, "경영 야생마", "s3:logoImageUrl1", 3, 0, 0),
                new LeagueTeamResponse(2L, 11L, "서어 뻬데뻬", "s3:logoImageUrl2", 6, 0, 0)
        );

        given(leagueQueryService.findTeamsByLeagueRound(leagueId, 2, true))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/teams", leagueId)
                .queryParam("round", "2")
                .queryParam("third_place_match", "true")
                .contentType(MediaType.APPLICATION_JSON)
        );

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 ID")
                        ),
                        queryParameters(
                                parameterWithName("round").description("라운드의 이름 ex. 4강->4, 결승->2"),
                                parameterWithName("third_place_match").optional()
                                        .description("3·4위전만 조회할지 여부. 3·4위전은 결승과 라운드 번호가 같아 이 값으로 구분한다")
                        ),
                        responseFields(
                                fieldWithPath("[].leagueTeamId").type(JsonFieldType.NUMBER).description("리그의 리그팀 ID"),
                                fieldWithPath("[].teamId").type(JsonFieldType.NUMBER).description("해당 리그팀의 팀 ID"),
                                fieldWithPath("[].teamName").type(JsonFieldType.STRING).description("리그에 참여하는 팀의 이름"),
                                fieldWithPath("[].logoImageUrl").type(JsonFieldType.STRING)
                                        .description("리그의 팀 로고 이미지 URL"),
                                fieldWithPath("[].sizeOfTeamPlayers").type(JsonFieldType.NUMBER)
                                        .description("리그팀 선수의 인원수"),
                                fieldWithPath("[].cheerCount").type(JsonFieldType.NUMBER).description("응원 수"),
                                fieldWithPath("[].cheerTalksCount").description("응원톡 수")
                        )
                ));
    }

    @Test
    void 리그_통계를_조회한다() throws Exception {
        // given
        Long leagueId = 1L;
        
        LeagueTeamResponse firstWinnerTeam = new LeagueTeamResponse(1L, 1L, "경영 야생마", "s3:logoImageUrl1", 3, null, null);
        LeagueTeamResponse secondWinnerTeam = new LeagueTeamResponse(2L, 2L, "서어 뻬데뻬", "s3:logoImageUrl2", 4, null, null);
        
        LeagueTeamResponse mostCheeredTeam = new LeagueTeamResponse(1L, 1L, "경영 야생마", "s3:logoImageUrl1", 3, 100, null);
        LeagueTeamResponse mostCheerTalksTeam = new LeagueTeamResponse(2L, 2L, "서어 뻬데뻬", "s3:logoImageUrl2", 4, null, 120);
        
        LeagueStatisticsResponse response = LeagueStatisticsResponse.builder()
                .firstWinnerTeam(firstWinnerTeam)
                .secondWinnerTeam(secondWinnerTeam)
                .mostCheeredTeam(mostCheeredTeam)
                .mostCheerTalksTeam(mostCheerTalksTeam)
                .cheerRanking(List.of(
                        new LeagueTeamRankingResponse(1, 1L, 1L, "경영 야생마", "s3:logoImageUrl1", 100, null),
                        new LeagueTeamRankingResponse(2, 2L, 2L, "서어 뻬데뻬", "s3:logoImageUrl2", 80, null)))
                .cheerTalksRanking(List.of(
                        new LeagueTeamRankingResponse(1, 2L, 2L, "서어 뻬데뻬", "s3:logoImageUrl2", null, 120)))
                .build();
        
        given(leagueQueryService.findLeagueStatistic(leagueId))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/statistics", leagueId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 ID")
                        ),
                        responseFields(
                                fieldWithPath("firstWinnerTeam").type(JsonFieldType.OBJECT).description("우승팀 정보"),
                                fieldWithPath("firstWinnerTeam.teamId").type(JsonFieldType.NUMBER).description("우승팀"),
                                fieldWithPath("firstWinnerTeam.leagueTeamId").type(JsonFieldType.NUMBER).description("우승팀의 리그팀 ID"),
                                fieldWithPath("firstWinnerTeam.teamName").type(JsonFieldType.STRING).description("우승팀 이름"),
                                fieldWithPath("firstWinnerTeam.logoImageUrl").type(JsonFieldType.STRING).description("우승팀 로고 이미지 URL"),
                                fieldWithPath("firstWinnerTeam.sizeOfTeamPlayers").type(JsonFieldType.NUMBER).description("우승팀 선수 수"),
                                fieldWithPath("secondWinnerTeam").type(JsonFieldType.OBJECT).description("준우승팀 정보"),
                                fieldWithPath("secondWinnerTeam.teamId").type(JsonFieldType.NUMBER).description("준우승팀 ID"),
                                fieldWithPath("secondWinnerTeam.leagueTeamId").type(JsonFieldType.NUMBER).description("준우승팀의 리그팀 ID"),
                                fieldWithPath("secondWinnerTeam.teamName").type(JsonFieldType.STRING).description("준우승팀 이름"),
                                fieldWithPath("secondWinnerTeam.logoImageUrl").type(JsonFieldType.STRING).description("준우승팀 로고 이미지 URL"),
                                fieldWithPath("secondWinnerTeam.sizeOfTeamPlayers").type(JsonFieldType.NUMBER).description("준우승팀 선수 수"),
                                fieldWithPath("mostCheeredTeam").type(JsonFieldType.OBJECT).description("최다 응원 팀 정보"),
                                fieldWithPath("mostCheeredTeam.leagueTeamId").type(JsonFieldType.NUMBER).description("최다 응원 팀의 리그팀 ID"),
                                fieldWithPath("mostCheeredTeam.teamId").type(JsonFieldType.NUMBER).description("최다 응원 팀 ID"),
                                fieldWithPath("mostCheeredTeam.teamName").type(JsonFieldType.STRING).description("최다 응원 팀 이름"),
                                fieldWithPath("mostCheeredTeam.logoImageUrl").type(JsonFieldType.STRING).description("최다 응원 팀 로고 이미지 URL"),
                                fieldWithPath("mostCheeredTeam.sizeOfTeamPlayers").type(JsonFieldType.NUMBER).description("최다 응원 팀 선수 수"),
                                fieldWithPath("mostCheeredTeam.cheerCount").type(JsonFieldType.NUMBER).description("최다 응원 팀 응원 수"),
                                fieldWithPath("mostCheerTalksTeam").type(JsonFieldType.OBJECT).description("최다 응원톡 팀 정보"),
                                fieldWithPath("mostCheerTalksTeam.leagueTeamId").type(JsonFieldType.NUMBER).description("최다 응원톡 팀의 리그팀 ID"),
                                fieldWithPath("mostCheerTalksTeam.teamId").type(JsonFieldType.NUMBER).description("최다 응원톡 팀 ID"),
                                fieldWithPath("mostCheerTalksTeam.teamName").type(JsonFieldType.STRING).description("최다 응원톡 팀 이름"),
                                fieldWithPath("mostCheerTalksTeam.logoImageUrl").type(JsonFieldType.STRING).description("최다 응원톡 팀 로고 이미지 URL"),
                                fieldWithPath("mostCheerTalksTeam.sizeOfTeamPlayers").type(JsonFieldType.NUMBER).description("최다 응원톡 팀 선수 수"),
                                fieldWithPath("mostCheerTalksTeam.cheerTalksCount").type(JsonFieldType.NUMBER).description("최다 응원톡 팀 응원톡 수"),
                                fieldWithPath("cheerRanking").type(JsonFieldType.ARRAY).description("응원왕 순위. 종료된 경기의 응원 수 합계 기준 3위까지(공동 순위면 모두), 응원 수가 0인 팀 제외"),
                                fieldWithPath("cheerRanking[].ranking").type(JsonFieldType.NUMBER).description("순위 (공동 순위는 1,1,3 방식)"),
                                fieldWithPath("cheerRanking[].teamId").type(JsonFieldType.NUMBER).description("팀 ID"),
                                fieldWithPath("cheerRanking[].leagueTeamId").type(JsonFieldType.NUMBER).description("리그팀 ID"),
                                fieldWithPath("cheerRanking[].teamName").type(JsonFieldType.STRING).description("팀 이름"),
                                fieldWithPath("cheerRanking[].logoImageUrl").type(JsonFieldType.STRING).description("팀 로고 이미지 URL"),
                                fieldWithPath("cheerRanking[].cheerCount").type(JsonFieldType.NUMBER).description("응원 수 합계"),
                                fieldWithPath("cheerTalksRanking").type(JsonFieldType.ARRAY).description("댓글왕 순위. 종료된 경기의 활성 응원톡 수 기준 3위까지(공동 순위면 모두), 0건인 팀 제외"),
                                fieldWithPath("cheerTalksRanking[].ranking").type(JsonFieldType.NUMBER).description("순위 (공동 순위는 1,1,3 방식)"),
                                fieldWithPath("cheerTalksRanking[].teamId").type(JsonFieldType.NUMBER).description("팀 ID"),
                                fieldWithPath("cheerTalksRanking[].leagueTeamId").type(JsonFieldType.NUMBER).description("리그팀 ID"),
                                fieldWithPath("cheerTalksRanking[].teamName").type(JsonFieldType.STRING).description("팀 이름"),
                                fieldWithPath("cheerTalksRanking[].logoImageUrl").type(JsonFieldType.STRING).description("팀 로고 이미지 URL"),
                                fieldWithPath("cheerTalksRanking[].cheerTalksCount").type(JsonFieldType.NUMBER).description("응원톡 수")
                        )
                ));
    }

    @Test
    void 리그_득점왕을_조회한다() throws Exception {
        // given
        Long leagueId = 1L;
        
        List<TopScorerResponse> responses = List.of(
                new TopScorerResponse(1L, "진승희", "20", 1, 5, 1L, "경영 야생마", "https://example.com/logos/wildhorse.png"),
                new TopScorerResponse(2L, "이동규", "20", 2, 3, 2L, "서어 뻬데뻬", "https://example.com/logos/pedro.png"),
                new TopScorerResponse(3L, "이현제", "20", 3, 2, 1L, "경영 야생마", "https://example.com/logos/wildhorse.png")
        );
        
        given(leagueQueryService.findTop20ScorersByLeagueId(leagueId))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/top-scorers", leagueId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 ID")
                        ),
                        responseFields(
                                fieldWithPath("[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                fieldWithPath("[].playerName").type(JsonFieldType.STRING).description("선수 이름"),
                                fieldWithPath("[].admissionYear").type(JsonFieldType.STRING).description("선수 입학 년도"),
                                fieldWithPath("[].ranking").type(JsonFieldType.NUMBER).description("득점 순위"),
                                fieldWithPath("[].goalCount").type(JsonFieldType.NUMBER).description("득점 수"),
                                fieldWithPath("[].teamId").type(JsonFieldType.NUMBER).description("선수가 득점한 팀 ID (대회에서 가장 많이 득점한 팀, 같으면 마지막으로 득점한 팀). 팀이 삭제됐으면 null").optional(),
                                fieldWithPath("[].teamName").type(JsonFieldType.STRING).description("선수가 득점한 팀 이름. 팀이 삭제됐으면 null").optional(),
                                fieldWithPath("[].logoImageUrl").type(JsonFieldType.STRING).description("선수가 득점한 팀 로고 이미지 URL. 팀이 삭제됐거나 로고가 없으면 null").optional()
                        )
                ));
    }

    @Test
    void 리그_도움왕을_조회한다() throws Exception {
        // given
        Long leagueId = 1L;

        List<TopAssistResponse> responses = List.of(
                new TopAssistResponse(1L, "진승희", "20", 1, 4, 1L, "경영 야생마", "https://example.com/logos/wildhorse.png"),
                new TopAssistResponse(2L, "이동규", "20", 2, 2, 2L, "서어 뻬데뻬", "https://example.com/logos/pedro.png"),
                new TopAssistResponse(3L, "이현제", "20", 2, 2, null, null, null)
        );

        given(leagueQueryService.findTop20AssistsByLeagueId(leagueId))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/top-assists", leagueId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 ID")
                        ),
                        responseFields(
                                fieldWithPath("[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                fieldWithPath("[].playerName").type(JsonFieldType.STRING).description("선수 이름"),
                                fieldWithPath("[].admissionYear").type(JsonFieldType.STRING).description("선수 입학 년도"),
                                fieldWithPath("[].ranking").type(JsonFieldType.NUMBER).description("도움 순위"),
                                fieldWithPath("[].assistCount").type(JsonFieldType.NUMBER).description("도움 수 (종료된 경기만)"),
                                fieldWithPath("[].teamId").type(JsonFieldType.NUMBER).description("선수가 도움한 팀 ID (대회에서 가장 많이 도움한 팀, 같으면 마지막으로 도움한 팀). 팀이 삭제됐으면 null").optional(),
                                fieldWithPath("[].teamName").type(JsonFieldType.STRING).description("선수가 도움한 팀 이름. 팀이 삭제됐으면 null").optional(),
                                fieldWithPath("[].logoImageUrl").type(JsonFieldType.STRING).description("선수가 도움한 팀 로고 이미지 URL. 팀이 삭제됐거나 로고가 없으면 null").optional()
                        )
                ));
    }

    @Test
    void 리그를_하나_조회한다() throws Exception {
        // given
        Long leagueId = 1L;
        given(leagueQueryService.findLeagueDetail(leagueId))
                .willReturn(new LeagueDetailResponse(
                        "삼건물대회",
                        LocalDateTime.of(2024, 3, 25, 0, 0, 0),
                        LocalDateTime.of(2024, 3, 26, 0, 0, 0),
                        16,
                        4,
                        "진행 중",
                        3,
                        "SOCCER",
                        true
                , null));

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}", leagueId)
                .contentType(MediaType.APPLICATION_JSON)
        );

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 ID")
                        ),
                        responseFields(
                                fieldWithPath("name").type(JsonFieldType.STRING).description("리그 이름"),
                                fieldWithPath("startAt").type(JsonFieldType.STRING).description("리그 시작 시간"),
                                fieldWithPath("endAt").type(JsonFieldType.STRING).description("리그 종료 시간"),
                                fieldWithPath("inProgressRound").type(JsonFieldType.NUMBER).description("리그의 현재 라운드"),
                                fieldWithPath("maxRound").type(JsonFieldType.NUMBER).description("리그 총 라운드"),
                                fieldWithPath("leagueProgress").type(JsonFieldType.STRING).description("현재 대회 진행 상태"),
                                fieldWithPath("leagueTeamCount").type(JsonFieldType.NUMBER).description("대회에 참여중인 팀의 수"),
                                fieldWithPath("sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)"),
                                fieldWithPath("thirdPlaceMatchEnabled").type(JsonFieldType.BOOLEAN).description("3·4위전 진행 여부"),
                                fieldWithPath("bracketEnabled").type(JsonFieldType.BOOLEAN).description("대진표를 쓰는 대회인지. null 이면 아직 정하지 않음").optional()
                        )
                ));
    }

    @Test
    void 리그팀의_모든_선수를_조회한다() throws Exception {
        // given
        Long leagueTeamId = 1L;

        List<PlayerResponse> responses = List.of(
                new PlayerResponse(1L, 11L, "봄동나물진승희", "202022222", "20", 10, 5, null),
                new PlayerResponse(2L, 12L, "가을전어이동규", "202022221", "20", 7, 3, null)
        );

        given(leagueQueryService.findPlayersByLeagueTeam(eq(leagueTeamId), any()))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/teams/{leagueTeamId}/players", leagueTeamId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueTeamId").description("리그 팀의 ID")
                        ),
                        responseFields(
                                fieldWithPath("[].playerId").type(JsonFieldType.NUMBER).description("대회 팀 선수 ID"),
                                fieldWithPath("[].teamPlayerId").type(JsonFieldType.NUMBER).description("팀선수 ID (라인업 등록 시 사용)"),
                                fieldWithPath("[].name").type(JsonFieldType.STRING).description("대회 팀 선수 이름"),
                                fieldWithPath("[].studentNumber").type(JsonFieldType.STRING).description("관리 권한이 있는 매니저에게는 전체 학번, 그 밖(비로그인, 다른 학교 매니저)에는 앞 4자리만 남기고 나머지를 '*' 로 가린 값. 학번이 없거나 4자리 이하면 없다"),
                                fieldWithPath("[].admissionYear").type(JsonFieldType.STRING).description("입학연도 두 자리(학번의 3, 4번째 자리). 학번이 없거나 형식이 맞지 않으면 없다"),
                                fieldWithPath("[].jerseyNumber").type(JsonFieldType.NUMBER).description("대회 팀 선수 등번호(nullable)"),
                                fieldWithPath("[].totalGoalCount").type(JsonFieldType.NUMBER).description("선수의 전체 골 개수")
                        )
                ));
    }

    @Test
    void 매니저가_생성한_모든_리그와_진행중_경기를_조회한다() throws Exception {

        // given
        List<GameTeamResponse> gameTeams = List.of(
                new GameTeamResponse(1L, "경영 야생마", "이미지 이미지", 1, 0),
                new GameTeamResponse(2L, "서어 뼤데뻬", "이미지 이미지", 0, 0)
        );

        LocalDateTime fixedDateTime = LocalDateTime.of(2024, 9, 11, 12, 0, 0);

        // 진행 중인 경기만
        List<GameDetailResponse> inProgressGames = List.of(
                new GameDetailResponse(1L, "PLAYING", fixedDateTime, false, gameTeams)
        );

        List<LeagueResponseWithInProgressGames> responses = List.of(
                new LeagueResponseWithInProgressGames(1L, "삼건물 대회", "진행 중", "SOCCER", inProgressGames));

        Cookie cookie = new Cookie(COOKIE_NAME, "temp-cookie");

        given(leagueQueryService.findLeaguesByManager(any(Member.class)))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/manager")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        requestCookies(
                                cookieWithName(COOKIE_NAME).description("로그인을 통해 얻은 토큰")
                        ),
                        responseFields(
                                fieldWithPath("[].id").type(JsonFieldType.NUMBER).description("리그의 ID"),
                                fieldWithPath("[].name").type(JsonFieldType.STRING).description("리그의 이름"),
                                fieldWithPath("[].state").type(JsonFieldType.STRING)
                                        .description("리그의 진행 상태 ex. 진행 중, 종료"),
                                fieldWithPath("[].sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)"),
                                fieldWithPath("[].inProgressGames").type(JsonFieldType.ARRAY).description("진행 중인 게임들"),
                                fieldWithPath("[].inProgressGames[].id").type(JsonFieldType.NUMBER)
                                        .description("진행 중인 게임의 ID"),
                                fieldWithPath("[].inProgressGames[].state").type(JsonFieldType.STRING)
                                        .description("진행 중인 게임의 상태"),
                                fieldWithPath("[].inProgressGames[].startTime").type(JsonFieldType.STRING)
                                        .description("진행 중인 게임의 시작 시간"),
                                fieldWithPath("[].inProgressGames[].isPkTaken").type(JsonFieldType.BOOLEAN)
                                        .description("승부차기 진출 여부"),
                                fieldWithPath("[].inProgressGames[].gameTeams").type(JsonFieldType.ARRAY)
                                        .description("게임에 속한 팀들"),
                                fieldWithPath("[].inProgressGames[].gameTeams[].gameTeamId").type(JsonFieldType.NUMBER)
                                        .description("게임 팀의 ID"),
                                fieldWithPath("[].inProgressGames[].gameTeams[].gameTeamName").type(
                                        JsonFieldType.STRING).description("게임 팀의 이름"),
                                fieldWithPath("[].inProgressGames[].gameTeams[].logoImageUrl").type(
                                        JsonFieldType.STRING).description("게임 팀의 로고 이미지 URL"),
                                fieldWithPath("[].inProgressGames[].gameTeams[].score").type(JsonFieldType.NUMBER)
                                        .description("게임 팀의 점수"),
                                fieldWithPath("[].inProgressGames[].gameTeams[].pkScore").type(JsonFieldType.NUMBER)
                                        .description("게임 팀의 승부차기 점수")
                        )
                ));
    }

    @Test
    void 매니저가_생성한_모든_리그를_조회한다() throws Exception {

        // given
        LocalDateTime fixedDateTime = LocalDateTime.of(2024, 9, 11, 12, 0, 0);
        List<LeagueResponseToManage> responses = List.of(
                new LeagueResponseToManage(1L, "삼건물 대회", "진행 중", 2, 16, fixedDateTime,
                        fixedDateTime, "SOCCER", true, null),
                new LeagueResponseToManage(2L, "탁구 대회", "시작 전", 2, 16, fixedDateTime,
                        fixedDateTime, "SOCCER", false, null));

        Cookie cookie = new Cookie(COOKIE_NAME, "temp-cookie");

        given(leagueQueryService.findLeaguesByManagerToManage(any(Member.class)))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/manager/manage")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        requestCookies(
                                cookieWithName(COOKIE_NAME).description("로그인을 통해 얻은 토큰")
                        ),
                        responseFields(
                                fieldWithPath("[].id").type(JsonFieldType.NUMBER).description("리그의 ID"),
                                fieldWithPath("[].name").type(JsonFieldType.STRING).description("리그의 이름"),
                                fieldWithPath("[].leagueProgress").type(JsonFieldType.STRING)
                                        .description("리그의 진행 상태 ex. 진행 중, 종료"),
                                fieldWithPath("[].sizeOfLeagueTeams").type(JsonFieldType.NUMBER).description("리그 팀의 수"),
                                fieldWithPath("[].maxRound").type(JsonFieldType.NUMBER).description("리그의 최대 라운드"),
                                fieldWithPath("[].startAt").type(JsonFieldType.STRING).description("리그 시작 날짜"),
                                fieldWithPath("[].endAt").type(JsonFieldType.STRING).description("리그 종료 날짜"),
                                fieldWithPath("[].sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)"),
                                fieldWithPath("[].thirdPlaceMatchEnabled").type(JsonFieldType.BOOLEAN).description("3·4위전 진행 여부"),
                                fieldWithPath("[].bracketEnabled").type(JsonFieldType.BOOLEAN).description("대진표를 쓰는 대회인지. null 이면 아직 정하지 않음").optional()
                        )
                ));
    }

    @Test
    void 리그의_정보와_리그에_속한_모든_경기를_조회한다() throws Exception {
        // given
        Long leagueId = 1L;

        List<LeagueResponseWithGames.GameDetail.GameTeam> playingGameTeams = List.of(
                new GameTeam(1L, 11L, "게임팀1", "이미지url", 1, 0),
                new GameTeam(2L, 12L, "게임팀2", "이미지url", 1, 0)
        );
        List<LeagueResponseWithGames.GameDetail.GameTeam> scheduledGameTeams = List.of(
                new GameTeam(3L, 13L, "게임팀3", "이미지url", 1, 0),
                new GameTeam(4L, 14L, "게임팀4", "이미지url", 1, 0)
        );
        List<LeagueResponseWithGames.GameDetail.GameTeam> finishedGameTeams = List.of(
                new GameTeam(5L, 15L, "게임팀5", "이미지url", 1, 0),
                new GameTeam(6L, 16L, "게임팀6", "이미지url", 1, 0)
        );
        List<LeagueResponseWithGames.GameDetail> playingGames = List.of(
                new GameDetail(1L, "PLAYING", LocalDateTime.of(2024, 8, 11, 13, 30), false,
                        playingGameTeams)
        );
        List<LeagueResponseWithGames.GameDetail> finishedGames = List.of(
                new GameDetail(2L, "FINISHED", LocalDateTime.of(2024, 8, 11, 13, 30), false,
                        finishedGameTeams)
        );
        List<LeagueResponseWithGames.GameDetail> scheduledGames = List.of(
                new GameDetail(3L, "SCHEDULED", LocalDateTime.of(2024, 8, 11, 13, 30), false,
                        scheduledGameTeams)
        );
        LeagueResponseWithGames response = new LeagueResponseWithGames(
                1L, "첫번째 리그", 6, 16, LocalDateTime.of(2024, 8, 11, 13, 30), LocalDateTime.of(2024, 8, 30, 13, 30),
                "SOCCER", true, playingGames, scheduledGames, finishedGames
        );

        given(leagueQueryService.findLeagueAndGames(leagueId))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/games", leagueId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 Id")
                        ),
                        responseFields(
                                fieldWithPath("id").type(JsonFieldType.NUMBER).description("리그 ID"),
                                fieldWithPath("name").type(JsonFieldType.STRING).description("리그 이름"),
                                fieldWithPath("sizeOfLeagueTeams").type(JsonFieldType.NUMBER).description("리그 팀 수"),
                                fieldWithPath("maxRound").type(JsonFieldType.NUMBER).description("리그 최대 라운드"),
                                fieldWithPath("startAt").type(JsonFieldType.STRING).description("리그 시작 시간"),
                                fieldWithPath("endAt").type(JsonFieldType.STRING).description("리그 종료 시간"),
                                fieldWithPath("sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)"),
                                fieldWithPath("thirdPlaceMatchEnabled").type(JsonFieldType.BOOLEAN).description("3·4위전 진행 여부"),
                                fieldWithPath("playingGames").type(JsonFieldType.ARRAY).description("진행 중인 경기 목록"),
                                fieldWithPath("playingGames[].id").type(JsonFieldType.NUMBER).description("경기 ID"),
                                fieldWithPath("playingGames[].state").type(JsonFieldType.STRING).description("경기 상태"),
                                fieldWithPath("playingGames[].startTime").type(JsonFieldType.STRING)
                                        .description("경기 시작 시간"),
                                fieldWithPath("playingGames[].isPkTaken").type(JsonFieldType.BOOLEAN)
                                        .description("승부차기 진출 여부"),
                                fieldWithPath("playingGames[].gameTeams").type(JsonFieldType.ARRAY)
                                        .description("경기 팀 목록"),
                                fieldWithPath("playingGames[].gameTeams[].gameTeamId").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 ID"),
                                fieldWithPath("playingGames[].gameTeams[].teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 원본 ID. GET /leagues/{leagueId}/teams 의 teamId 와 같아 두 응답을 이어 붙일 때 쓴다"),
                                fieldWithPath("playingGames[].gameTeams[].gameTeamName").type(JsonFieldType.STRING)
                                        .description("경기 팀 이름"),
                                fieldWithPath("playingGames[].gameTeams[].logoImageUrl").type(JsonFieldType.STRING)
                                        .description("경기 팀 로고 이미지 URL"),
                                fieldWithPath("playingGames[].gameTeams[].score").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 점수"),
                                fieldWithPath("playingGames[].gameTeams[].pkScore").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 승부차기 점수"),

                                fieldWithPath("scheduledGames").type(JsonFieldType.ARRAY).description("예정된 경기 목록"),
                                fieldWithPath("scheduledGames[].id").type(JsonFieldType.NUMBER).description("경기 ID"),
                                fieldWithPath("scheduledGames[].state").type(JsonFieldType.STRING).description("경기 상태"),
                                fieldWithPath("scheduledGames[].startTime").type(JsonFieldType.STRING)
                                        .description("경기 시작 시간"),
                                fieldWithPath("scheduledGames[].isPkTaken").type(JsonFieldType.BOOLEAN)
                                        .description("승부차기 진출 여부"),
                                fieldWithPath("scheduledGames[].gameTeams").type(JsonFieldType.ARRAY)
                                        .description("경기 팀 목록"),
                                fieldWithPath("scheduledGames[].gameTeams[].gameTeamId").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 ID"),
                                fieldWithPath("scheduledGames[].gameTeams[].teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 원본 ID. GET /leagues/{leagueId}/teams 의 teamId 와 같아 두 응답을 이어 붙일 때 쓴다"),
                                fieldWithPath("scheduledGames[].gameTeams[].gameTeamName").type(JsonFieldType.STRING)
                                        .description("경기 팀 이름"),
                                fieldWithPath("scheduledGames[].gameTeams[].logoImageUrl").type(JsonFieldType.STRING)
                                        .description("경기 팀 로고 이미지 URL"),
                                fieldWithPath("scheduledGames[].gameTeams[].score").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 점수"),
                                fieldWithPath("scheduledGames[].gameTeams[].pkScore").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 승부차기 점수"),

                                fieldWithPath("finishedGames").type(JsonFieldType.ARRAY).description("완료된 경기 목록"),
                                fieldWithPath("finishedGames[].id").type(JsonFieldType.NUMBER).description("경기 ID"),
                                fieldWithPath("finishedGames[].state").type(JsonFieldType.STRING).description("경기 상태"),
                                fieldWithPath("finishedGames[].startTime").type(JsonFieldType.STRING)
                                        .description("경기 시작 시간"),
                                fieldWithPath("finishedGames[].isPkTaken").type(JsonFieldType.BOOLEAN)
                                        .description("승부차기 진출 여부"),
                                fieldWithPath("finishedGames[].gameTeams").type(JsonFieldType.ARRAY)
                                        .description("경기 팀 목록"),
                                fieldWithPath("finishedGames[].gameTeams[].gameTeamId").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 ID"),
                                fieldWithPath("finishedGames[].gameTeams[].teamId").type(JsonFieldType.NUMBER)
                                        .description("팀 원본 ID. GET /leagues/{leagueId}/teams 의 teamId 와 같아 두 응답을 이어 붙일 때 쓴다"),
                                fieldWithPath("finishedGames[].gameTeams[].gameTeamName").type(JsonFieldType.STRING)
                                        .description("경기 팀 이름"),
                                fieldWithPath("finishedGames[].gameTeams[].logoImageUrl").type(JsonFieldType.STRING)
                                        .description("경기 팀 로고 이미지 URL"),
                                fieldWithPath("finishedGames[].gameTeams[].score").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 점수"),
                                fieldWithPath("finishedGames[].gameTeams[].pkScore").type(JsonFieldType.NUMBER)
                                        .description("경기 팀 승부차기 점수")
                        )
                ));
    }

    @Test
    void 연도별_득점왕을_조회한다() throws Exception {
        // given
        Integer year = 2024;
        
        List<TopScorerResponse> responses = List.of(
                new TopScorerResponse(1L, "김득점", "22", 1, 15, null, null, null),
                new TopScorerResponse(2L, "이골잡이", "21", 2, 12, null, null, null),
                new TopScorerResponse(3L, "박슈터", "23", 3, 10, null, null, null),
                new TopScorerResponse(4L, "최킬러", "22", 4, 8, null, null, null),
                new TopScorerResponse(5L, "정스트라이커", "21", 5, 7, null, null, null)
        );
        
        given(leagueQueryService.findTopScorersByYear(year, 1L, SportType.SOCCER, 5))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/top-scorers")
                .queryParam("year", String.valueOf(year))
                .queryParam("organizationId", "1")
                .queryParam("sportType", "SOCCER")
                .queryParam("limit", "5")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("year").description("조회할 연도 (default 값 2025)"),
                                parameterWithName("organizationId").description("조직 ID 필터 (선택사항, 학교 등)").optional(),
                                parameterWithName("sportType").description("종목 필터 (선택사항, SOCCER, BASKETBALL)").optional(),
                                parameterWithName("limit").description("조회할 선수 수 (default 값 5)")
                        ),
                        responseFields(
                                fieldWithPath("[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                fieldWithPath("[].playerName").type(JsonFieldType.STRING).description("선수 이름"),
                                fieldWithPath("[].admissionYear").type(JsonFieldType.STRING).description("선수 학번"),
                                fieldWithPath("[].ranking").type(JsonFieldType.NUMBER).description("득점 순위").optional(),
                                fieldWithPath("[].goalCount").type(JsonFieldType.NUMBER).description("총 득점 수 (해당 연도 모든 리그 합산)"),
                                fieldWithPath("[].teamId").type(JsonFieldType.NUMBER).description("선수가 득점한 팀 ID (연도별 조회에서는 아직 항상 null)").optional(),
                                fieldWithPath("[].teamName").type(JsonFieldType.STRING).description("선수가 득점한 팀 이름 (연도별 조회에서는 아직 항상 null)").optional(),
                                fieldWithPath("[].logoImageUrl").type(JsonFieldType.STRING).description("선수가 득점한 팀 로고 이미지 URL (연도별 조회에서는 아직 항상 null)").optional()
                        )
                ));
    }

    @Test
    void 최근_대회_요약_정보를_조회한다() throws Exception {
        // given
        LeagueRecentSummaryResponse response = new LeagueRecentSummaryResponse(
                List.of(
                        new LeagueRecentSummaryResponse.LeagueRecord(7L, "종료된 축구대회 7", "서어 뻬데뻬", "SOCCER"),
                        new LeagueRecentSummaryResponse.LeagueRecord(6L, "종료된 축구대회 6", "경영 야생마", "SOCCER")
                ),
                List.of(
                        new LeagueRecentSummaryResponse.TopScorer(4L, "22", 1, "고병룡", "경영대학", 4),
                        new LeagueRecentSummaryResponse.TopScorer(5L, "20", 2, "박주장", "사회과학대학", 2)
                )
        );

        given(leagueQueryService.findRecentSummary(null, 1L, SportType.SOCCER, 2, 2))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/recent-summary")
                .queryParam("organizationId", "1")
                .queryParam("sportType", "SOCCER")
                .queryParam("recordLimit", "2")
                .queryParam("topScorerLimit", "2")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("year").description("조회할 연도 (선택사항, 미입력 시 최근 종료 대회의 연도)").optional(),
                                parameterWithName("organizationId").description("조직 ID 필터 (선택사항, 학교 등)").optional(),
                                parameterWithName("sportType").description("종목 필터 (선택사항, SOCCER, BASKETBALL)").optional(),
                                parameterWithName("recordLimit").description("대회 기록 최대 개수 (default 값 5)"),
                                parameterWithName("topScorerLimit").description("득점왕 최대 개수 (default 값 5)")
                        ),
                        responseFields(
                                fieldWithPath("records").type(JsonFieldType.ARRAY).description("대회 기록 목록"),
                                fieldWithPath("records[].leagueId").type(JsonFieldType.NUMBER).description("대회 ID"),
                                fieldWithPath("records[].name").type(JsonFieldType.STRING).description("대회 이름"),
                                fieldWithPath("records[].winnerTeamName").type(JsonFieldType.STRING).description("우승 팀 이름"),
                                fieldWithPath("records[].sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)"),
                                fieldWithPath("topScorers").type(JsonFieldType.ARRAY).description("연도별 득점왕 목록"),
                                fieldWithPath("topScorers[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                fieldWithPath("topScorers[].admissionYear").type(JsonFieldType.STRING).description("선수 학번"),
                                fieldWithPath("topScorers[].rank").type(JsonFieldType.NUMBER).description("득점 순위"),
                                fieldWithPath("topScorers[].playerName").type(JsonFieldType.STRING).description("선수 이름"),
                                fieldWithPath("topScorers[].unit").type(JsonFieldType.STRING).description("선수 소속 단위"),
                                fieldWithPath("topScorers[].totalGoals").type(JsonFieldType.NUMBER).description("총 득점 수")
                        )
                ));
    }

    @Test
    void 최근_리그의_게임_목록을_조회한다() throws Exception {
        // given
        List<RecentLeagueGamesResponse> responses = List.of(
                new RecentLeagueGamesResponse(
                        1L,
                        "2025 외대 월드컵",
                        "IN_PROGRESS",
                        "SOCCER",
                        List.of(
                                new RecentLeagueGamesResponse.GameResponse(
                                        1L,
                                        LocalDateTime.of(2026, 3, 1, 10, 0),
                                        new QuarterResponse("FIRST_HALF", "전반전"),
                                        "결승전",
                                        2,
                                        false,
                                        "abc123",
                                        "PLAYING",
                                        List.of(
                                                new RecentLeagueGamesResponse.GameResponse.TeamResponse(1L, "팀 A", "http://logo.com/a.png", 2, null),
                                                new RecentLeagueGamesResponse.GameResponse.TeamResponse(2L, "팀 B", "http://logo.com/b.png", 1, null)
                                        ),
                                        false
                                )
                        )
                )
        );

        given(leagueQueryService.findRecentLeaguesGames(null, null))
                .willReturn(responses);

        // when
        ResultActions result = mockMvc.perform(get("/leagues/recent/games")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("organizationId").description("조직 ID 필터 (선택사항, 학교 등)").optional(),
                                parameterWithName("sportType").description("종목 필터 (선택사항, SOCCER, BASKETBALL)").optional()
                        ),
                        responseFields(
                                fieldWithPath("[].leagueId").type(JsonFieldType.NUMBER).description("리그의 ID"),
                                fieldWithPath("[].leagueName").type(JsonFieldType.STRING).description("리그의 이름"),
                                fieldWithPath("[].leagueProgress").type(JsonFieldType.STRING).description("리그 진행 상태 (BEFORE_START, IN_PROGRESS, FINISHED)"),
                                fieldWithPath("[].sportType").type(JsonFieldType.STRING).description("종목 (SOCCER, BASKETBALL)"),
                                fieldWithPath("[].games").type(JsonFieldType.ARRAY).description("경기 목록"),
                                fieldWithPath("[].games[].id").type(JsonFieldType.NUMBER).description("경기 ID"),
                                fieldWithPath("[].games[].startTime").type(JsonFieldType.STRING).description("경기 시작 시간"),
                                fieldWithPath("[].games[].gameQuarter").type(JsonFieldType.OBJECT).description("현재 경기 쿼터"),
                                fieldWithPath("[].games[].gameQuarter.key").type(JsonFieldType.STRING).description("경기 쿼터 키"),
                                fieldWithPath("[].games[].gameQuarter.label").type(JsonFieldType.STRING).description("경기 쿼터 표시명"),
                                fieldWithPath("[].games[].gameName").type(JsonFieldType.STRING).description("경기 이름"),
                                fieldWithPath("[].games[].round").type(JsonFieldType.NUMBER).description("경기 라운드"),
                                fieldWithPath("[].games[].thirdPlaceMatch").type(JsonFieldType.BOOLEAN)
                                        .description("3·4위전 여부. 3·4위전과 결승은 참가 팀 수가 같아 round 값이 둘 다 2 라, 이 값으로 구분한다"),
                                fieldWithPath("[].games[].videoId").type(JsonFieldType.STRING).description("경기 영상 ID").optional(),
                                fieldWithPath("[].games[].state").type(JsonFieldType.STRING).description("경기 상태 (PLAYING, FINISHED, SCHEDULED)"),
                                fieldWithPath("[].games[].isPkTaken").type(JsonFieldType.BOOLEAN).description("승부차기 진출 여부"),
                                fieldWithPath("[].games[].gameTeams").type(JsonFieldType.ARRAY).description("경기 팀 목록"),
                                fieldWithPath("[].games[].gameTeams[].gameTeamId").type(JsonFieldType.NUMBER).description("경기 팀 ID"),
                                fieldWithPath("[].games[].gameTeams[].gameTeamName").type(JsonFieldType.STRING).description("경기 팀 이름"),
                                fieldWithPath("[].games[].gameTeams[].logoImageUrl").type(JsonFieldType.STRING).description("팀 로고 이미지 URL"),
                                fieldWithPath("[].games[].gameTeams[].score").type(JsonFieldType.NUMBER).description("팀 점수"),
                                fieldWithPath("[].games[].gameTeams[].pkScore").type(JsonFieldType.NUMBER).description("팀 승부차기 점수").optional()
                        )
                ));
    }

    @Test
    void 리그의_활성_응원톡_수를_조회한다() throws Exception {
        // given
        Long leagueId = 1L;

        given(leagueQueryService.findCheerTalkCount(leagueId))
                .willReturn(new LeagueCheerTalkCountResponse(6L));

        // when
        ResultActions result = mockMvc.perform(get("/leagues/{leagueId}/cheer-count", leagueId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("leagueId").description("리그의 ID")
                        ),
                        responseFields(
                                fieldWithPath("cheerTalkCount").type(JsonFieldType.NUMBER).description("리그 전체 활성 응원톡 수")
                        )
                ));
    }
}
