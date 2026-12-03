package com.sports.server.query.presentation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;

import com.sports.server.command.game.domain.GameResult;
import com.sports.server.command.league.domain.SportType;
import com.sports.server.query.dto.response.*;
import com.sports.server.query.dto.response.QuarterResponse;
import com.sports.server.support.DocumentationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.restdocs.payload.FieldDescriptor;
import org.springframework.restdocs.payload.JsonFieldType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.request.RequestDocumentation.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class TeamQueryControllerTest extends DocumentationTest {

    @Test
    void 단과대별_팀_유무를_조회한다() throws Exception {
        // given
        List<UnitResponse> response = List.of(
                new UnitResponse(1L, "영어대학", true),
                new UnitResponse(2L, "서양어대학", false),
                new UnitResponse(3L, "사회과학대학", true),
                new UnitResponse(4L, "경영대학", true),
                new UnitResponse(5L, "기타", false)
        );

        given(teamQueryService.getUnitsWithTeams(nullable(SportType.class), nullable(Long.class))).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/teams/units")
                .param("sportType", "SOCCER")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("sportType").description("종목 필터 (SOCCER, BASKETBALL)").optional(),
                                parameterWithName("organizationId").description("조직 ID 필터 (학교 등)").optional()
                        ),
                        responseFields(
                                fieldWithPath("[].id").type(JsonFieldType.NUMBER).description("단과대 ID"),
                                fieldWithPath("[].unitName").type(JsonFieldType.STRING).description("단과대 이름"),
                                fieldWithPath("[].hasTeam").type(JsonFieldType.BOOLEAN).description("해당 단과대에 팀 존재 여부")
                        )
                ));
    }

    @Test
    void 모든_팀을_조회한다() throws Exception {
        // given
        List<String> units = List.of("사회과학대학", "영어대학");
        List<TeamResponse> response = List.of(
                new TeamResponse(1L, "정치외교학과 PSD", "s3:logoImageUrl1", "사회과학대학", "#F7CAC9", "SOCCER"),
                new TeamResponse(2L, "국제통상학과 무역풍", "s3:logoImageUrl2", "사회과학대학", "#92A8D1", "SOCCER"),
                new TeamResponse(3L, "영어영문학과", "s3:logoImageUrl2", "영어대학", "#92A8D1", "SOCCER")
        );

        given(teamQueryService.getAllTeamsByUnits(any(), nullable(SportType.class), nullable(Long.class))).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/teams")
                .param("units", "사회과학대학", "영어대학")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("units").description("필터링할 소속 리스트 (영어대학, 서양어대학, 아시아언어문화대학," +
                                        " 중국학대학, 일본어대학, 사회과학대학, 상경대학, 경영대학, 사범대학, AI융합대학, 국제학부, LD/LT학부," +
                                        " KFL학부, 자유전공학부, 기타)").optional(),
                                parameterWithName("sportType").description("종목 필터 (SOCCER, BASKETBALL)").optional(),
                                parameterWithName("organizationId").description("조직 ID 필터 (학교 등)").optional()
                        ),
                        responseFields(
                                combineFields(
                                        fieldWithPath("[].id").type(JsonFieldType.NUMBER).description("팀의 ID"),
                                        getTeamResponseFields("[].")
                                )
                        )
                ));
    }

    @Test
    void 팀을_상세_조회한다() throws Exception {
        // given
        Long teamId = 1L;
        List<TeamDetailResponse.TeamTopScorer> topScorers = List.of(
                new TeamDetailResponse.TeamTopScorer(1L, "21", 1, "양선수", 5),
                new TeamDetailResponse.TeamTopScorer(2L, "20",2, "김선수", 2),
                new TeamDetailResponse.TeamTopScorer(3L, "19",2, "박선수", 2)
        );

        List<TeamDetailResponse.Trophy> trophies = List.of(
                new TeamDetailResponse.Trophy(1L, "2025 외대 월드컵", "우승"),
                new TeamDetailResponse.Trophy(2L, "2024 트로이카", "준우승")
        );

        List<PlayerResponse> teamPlayers = List.of(
                new PlayerResponse(1L, 10L, "양선수", "202500001", "25", 7, 5, null),
                new PlayerResponse(2L, 20L, "김선수", "202500002", "25", 11, 2, null),
                new PlayerResponse(3L, 30L, "박선수", "202500003", "25", 9, 2, null)
        );

        TeamDetailResponse response = new TeamDetailResponse(
                1L, "정치외교학과 PSD", "s3:logoImageUrl1", "사회과학대학", "#F7CAC9", "SOCCER", teamPlayers,
                5, 2, 3, topScorers, trophies);

        given(teamQueryService.getTeamDetail(eq(teamId), any())).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/teams/{teamId}", teamId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("teamId").description("팀 ID")
                        ),
                        responseFields(
                                combineFields(
                                        getTeamDetailResponseFields(""),
                                        fieldWithPath("teamPlayers").type(JsonFieldType.ARRAY).description("팀에 소속된 전체 선수"),
                                        fieldWithPath("teamPlayers[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                        fieldWithPath("teamPlayers[].teamPlayerId").type(JsonFieldType.NUMBER).description("팀선수 ID"),
                                        fieldWithPath("teamPlayers[].name").type(JsonFieldType.STRING).description("선수 이름"),
                                        fieldWithPath("teamPlayers[].studentNumber").type(JsonFieldType.STRING).description("관리 권한이 있는 매니저에게는 전체 학번, 그 밖(비로그인, 다른 학교 매니저)에는 앞 4자리만 남기고 나머지를 '*' 로 가린 값. 학번이 없거나 4자리 이하면 없다"),
                                        fieldWithPath("teamPlayers[].admissionYear").type(JsonFieldType.STRING).description("입학연도 두 자리(학번의 3, 4번째 자리). 학번이 없거나 형식이 맞지 않으면 없다"),
                                        fieldWithPath("teamPlayers[].jerseyNumber").type(JsonFieldType.NUMBER).description("선수 등번호").optional(),
                                        fieldWithPath("teamPlayers[].totalGoalCount").type(JsonFieldType.NUMBER).description("선수의 리그 내 총 득점 수"),

                                        fieldWithPath("winCount").type(JsonFieldType.NUMBER).description("팀의 전체 승리 횟수"),
                                        fieldWithPath("drawCount").type(JsonFieldType.NUMBER).description("팀의 전체 무승부 횟수"),
                                        fieldWithPath("loseCount").type(JsonFieldType.NUMBER).description("팀의 전체 패배 횟수"),
                                        fieldWithPath("topScorers").type(JsonFieldType.ARRAY).description("팀 내 골 득점 순위 (최대 20명)"),
                                        getTeamTopScorerFields("topScorers[]."),
                                        fieldWithPath("trophies").type(JsonFieldType.ARRAY).description("팀의 트로피"),
                                        getTrophyFields("trophies[].")
                                )
                        )
                ));
    }

    @Test
    void 팀에_소속된_모든_선수를_조회한다() throws Exception {
        // given
        Long teamId = 1L;
        List<PlayerResponse> players = List.of(
                new PlayerResponse(1L, 10L, "양선수", "202500001", "25", 7, 5, null),
                new PlayerResponse(2L, 20L, "김선수", "202500002", "25", 11, 2, null),
                new PlayerResponse(3L, 30L, "박선수", "202500003", "25", 9, 2, null)
        );

        given(teamQueryService.getAllTeamPlayers(eq(teamId), any())).willReturn(players);

        // when
        ResultActions result = mockMvc.perform(get("/teams/{teamId}/players", teamId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("teamId").description("팀 ID")
                        ),
                        responseFields(
                                fieldWithPath("[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                fieldWithPath("[].teamPlayerId").type(JsonFieldType.NUMBER).description("팀선수 ID"),
                                fieldWithPath("[].name").type(JsonFieldType.STRING).description("선수 이름"),
                                fieldWithPath("[].studentNumber").type(JsonFieldType.STRING).description("관리 권한이 있는 매니저에게는 전체 학번, 그 밖(비로그인, 다른 학교 매니저)에는 앞 4자리만 남기고 나머지를 '*' 로 가린 값. 학번이 없거나 4자리 이하면 없다"),
                                fieldWithPath("[].admissionYear").type(JsonFieldType.STRING).description("입학연도 두 자리(학번의 3, 4번째 자리). 학번이 없거나 형식이 맞지 않으면 없다"),
                                fieldWithPath("[].jerseyNumber").type(JsonFieldType.NUMBER).description("선수 등번호").optional(),
                                fieldWithPath("[].totalGoalCount").type(JsonFieldType.NUMBER).description("선수의 리그 내 총 득점 수")
                        )
                ));
    }

    @Test
    void 팀이_참가한_모든_경기를_조회한다() throws Exception {
        // given
        Long teamId = 1L;

        List<GameDetailResponse.TeamResponse> gameTeams1 = List.of(
                new GameDetailResponse.TeamResponse(1L, 11L, "정치외교학과 PSD", "s3:logoImageUrl1", 3, 0,"#00000"),
                new GameDetailResponse.TeamResponse(2L, 22L, "국제통상학과 무역풍", "s3:logoImageUrl2", 1, 0,"#00000")
        );
        List<GameDetailResponse.TeamResponse> gameTeams2 = List.of(
                new GameDetailResponse.TeamResponse(3L, 11L, "정치외교학과 PSD", "s3:logoImageUrl1", 1, 2, "#00000"),
                new GameDetailResponse.TeamResponse(4L, 44L, "LD학부", "s3:logoImageUrl3", 1, 1, "#00000")
        );

        List<GameDetailResponse> response = List.of(
                new GameDetailResponse(1L, LocalDateTime.of(2025, 8, 21, 19, 30, 0), "video-id", new QuarterResponse("SECOND_HALF", "후반전"), "혁명 대전 결승",
                        gameTeams1, "PLAYING", 2, false, false,1L, "혁명 대전"),
                new GameDetailResponse(2L, LocalDateTime.of(2024, 10, 10, 13, 0, 0), "video-id", new QuarterResponse("PENALTY_SHOOTOUT", "승부차기"), "외교 대전 4강",
                        gameTeams2, "FINISHED", 4, false, true, 2L,"외교 대전")
        );

        given(gameQueryService.getAllGamesDetailByTeam(teamId)).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/teams/{teamId}/games", teamId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("teamId").description("팀 ID")
                        ),
                        responseFields(
                                getGameDetailResponseFields("[].")
                        )
                ));
    }

    @Test
    void 팀별보기_페이지를_조회한다() throws Exception {
        // given
        List<String> units = List.of("사회과학대학", "기타");

        List<TeamDetailResponse.TeamTopScorer> topScorers = List.of(
                new TeamDetailResponse.TeamTopScorer(1L, "21", 1, "양선수", 5),
                new TeamDetailResponse.TeamTopScorer(2L, "20",2, "김선수", 2),
                new TeamDetailResponse.TeamTopScorer(3L, "19",2, "박선수", 2)
        );
        List<TeamDetailResponse.Trophy> trophies = List.of(
                new TeamDetailResponse.Trophy(1L, "2026 외대월드컵", "우승"),
                new TeamDetailResponse.Trophy(2L, "2025 삼건물대회", "준우승")
        );
        TeamDetailResponse teamDetail = new TeamDetailResponse(1L, "정치외교학과 PSD", "image url", "사회과학대학",
                "#000000", "SOCCER", null, 5, 1, 3, topScorers, trophies);


        List<GameDetailResponse.TeamResponse> gameTeams1 = List.of(
                new GameDetailResponse.TeamResponse(1L, 11L, "정치외교학과 PSD", "s3:logoImageUrl1", 3, 0, "#00000"),
                new GameDetailResponse.TeamResponse(2L, 22L, "국제통상학과 무역풍", "s3:logoImageUrl2", 1, 0, "#00000")
        );
        List<GameDetailResponse.TeamResponse> gameTeams2 = List.of(
                new GameDetailResponse.TeamResponse(3L, 11L, "정치외교학과 PSD", "s3:logoImageUrl1", 1, 2, "#00000"),
                new GameDetailResponse.TeamResponse(4L, 44L, "LD학부", "s3:logoImageUrl3", 1, 1, "#00000")
        );
        List<GameDetailResponse> recentGames = List.of(
                new GameDetailResponse(1L, LocalDateTime.of(2025, 8, 21, 19, 30, 0), "video-id", new QuarterResponse("SECOND_HALF", "후반전"), "혁명 대전 결승",
                        gameTeams1, "PLAYING", 2, false, false,1L, "혁명 대전"),
                new GameDetailResponse(2L, LocalDateTime.of(2024, 10, 10, 13, 0, 0), "video-id", new QuarterResponse("PENALTY_SHOOTOUT", "승부차기"), "외교 대전 4강",
                        gameTeams2, "FINISHED", 4, false, true, 2L,"외교 대전")
        );

        List<TeamSummaryResponse> teamSummaryResponses = List.of(new TeamSummaryResponse(teamDetail, recentGames));

        given(teamQueryService.getAllTeamsSummary(units, null, null)).willReturn(teamSummaryResponses);

        // when
        ResultActions result = mockMvc.perform(get("/teams/summary")
                .param("units", "사회과학대학", "기타")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect((status().isOk()))
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("units").description("필터링할 소속 리스트 (영어대학, 서양어대학, 아시아언어문화대학," +
                                        " 중국학대학, 일본어대학, 사회과학대학, 상경대학, 경영대학, 사범대학, AI융합대학, 국제학부, LD/LT학부," +
                                        " KFL학부, 자유전공학부, 기타)").optional(),
                                parameterWithName("sportType").description("종목 필터 (SOCCER, BASKETBALL)").optional(),
                                parameterWithName("organizationId").description("조직 ID 필터 (학교 등)").optional()
                        ),
                        responseFields(
                                combineFields(
                                        fieldWithPath("[].teamDetail").type(JsonFieldType.OBJECT).description("팀 세부 정보"),
                                        fieldWithPath("[].recentGames").type(JsonFieldType.ARRAY).description("최근 경기"),
                                        getTeamDetailResponseFields("[].teamDetail."),
                                        fieldWithPath("[].teamDetail.winCount").type(JsonFieldType.NUMBER).description("전체 승리 횟수"),
                                        fieldWithPath("[].teamDetail.drawCount").type(JsonFieldType.NUMBER).description("전체 무승부 횟수"),
                                        fieldWithPath("[].teamDetail.loseCount").type(JsonFieldType.NUMBER).description("전체 패배 횟수"),
                                        fieldWithPath("[].teamDetail.topScorers").type(JsonFieldType.ARRAY).description("팀 내 골 득점 순위 (최대 3명)"),
                                        getTeamTopScorerFields("[].teamDetail.topScorers[]."),
                                        fieldWithPath("[].teamDetail.trophies").type(JsonFieldType.ARRAY).description("팀의 트로피"),
                                        getTrophyFields("[].teamDetail.trophies[]."),
                                        getGameDetailResponseFields("[].recentGames[]."))
                        )
                )
        );
    }

    @Test
    void 팀_기록_목록을_조회한다() throws Exception {
        // given
        List<TeamRecordResponse> response = List.of(
                new TeamRecordResponse(1L, "정치외교학과 PSD", "s3:logoImageUrl1", "사회과학대학", "SOCCER",
                        new TeamRecordResponse.Record(6, 4, 1, 1, 13, 11, 5, 6),
                        List.of(
                                new TeamRecordResponse.RecentResult(31L, GameResult.WIN),
                                new TeamRecordResponse.RecentResult(28L, GameResult.DRAW),
                                new TeamRecordResponse.RecentResult(25L, GameResult.LOSE)
                        ),
                        new TeamRecordResponse.TopScorer(101L, "양선수", 5),
                        new TeamRecordResponse.TopAssister(102L, "김선수", 3)),
                new TeamRecordResponse(2L, "국제통상학과 무역풍", "s3:logoImageUrl2", "사회과학대학", "BASKETBALL",
                        new TeamRecordResponse.Record(0, 0, 0, 0, null, 0, 0, 0),
                        List.of(),
                        null,
                        null)
        );

        given(teamRecordQueryService.getTeamRecords(any(), nullable(SportType.class), nullable(Long.class)))
                .willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/teams/records")
                .param("units", "사회과학대학")
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        queryParameters(
                                parameterWithName("units").description("필터링할 소속 리스트 (영어대학, 서양어대학, 아시아언어문화대학," +
                                        " 중국학대학, 일본어대학, 사회과학대학, 상경대학, 경영대학, 사범대학, AI융합대학, 국제학부, LD/LT학부," +
                                        " KFL학부, 자유전공학부, 기타)").optional(),
                                parameterWithName("sportType").description("종목 필터 (SOCCER, BASKETBALL)").optional(),
                                parameterWithName("organizationId").description("조직 ID 필터 (학교 등)").optional()
                        ),
                        responseFields(
                                getTeamRecordFields("[].")
                        )
                ));
    }

    @Test
    void 팀_기록_상세를_조회한다() throws Exception {
        // given
        Long teamId = 1L;
        TeamRecordDetailResponse response = new TeamRecordDetailResponse(
                1L, "정치외교학과 PSD", "s3:logoImageUrl1", "사회과학대학", "SOCCER",
                new TeamRecordResponse.Record(2, 1, 1, 0, 4, 4, 2, 2),
                List.of(
                        new TeamRecordResponse.RecentResult(31L, GameResult.WIN),
                        new TeamRecordResponse.RecentResult(28L, GameResult.DRAW)
                ),
                new TeamRecordResponse.TopScorer(101L, "양선수", 3),
                new TeamRecordResponse.TopAssister(102L, "김선수", 2),
                List.of(
                        new TeamRecordDetailResponse.GameRecord(35L, "혁명 대전 결승", LocalDateTime.of(2025, 9, 20, 19, 30, 0),
                                "SCHEDULED", 1L, "혁명 대전", null, 0, 0,
                                new TeamRecordDetailResponse.Opponent(2L, "국제통상학과 무역풍", "s3:logoImageUrl2", 0, 0)),
                        new TeamRecordDetailResponse.GameRecord(31L, "혁명 대전 4강", LocalDateTime.of(2025, 9, 13, 14, 0, 0),
                                "FINISHED", 1L, "혁명 대전", GameResult.WIN, 3, 0,
                                new TeamRecordDetailResponse.Opponent(3L, "LD학부", "s3:logoImageUrl3", 1, 0)),
                        new TeamRecordDetailResponse.GameRecord(28L, "혁명 대전 조별리그", LocalDateTime.of(2025, 9, 6, 14, 0, 0),
                                "FINISHED", 1L, "혁명 대전", GameResult.DRAW, 1, 0,
                                new TeamRecordDetailResponse.Opponent(4L, "영어영문학과", "s3:logoImageUrl4", 1, 0))
                ),
                List.of(
                        new TeamRecordDetailResponse.PlayerRecord(101L, 1001L, "양선수", 7, 3, 1),
                        new TeamRecordDetailResponse.PlayerRecord(102L, 1002L, "김선수", 11, 1, 2),
                        new TeamRecordDetailResponse.PlayerRecord(103L, 1003L, "박선수", null, 0, 0)
                )
        );

        given(teamRecordQueryService.getTeamRecordDetail(teamId)).willReturn(response);

        // when
        ResultActions result = mockMvc.perform(get("/teams/{teamId}/records", teamId)
                .contentType(MediaType.APPLICATION_JSON));

        // then
        result.andExpect(status().isOk())
                .andDo(restDocsHandler.document(
                        pathParameters(
                                parameterWithName("teamId").description("팀 ID")
                        ),
                        responseFields(
                                combineFields(
                                        getTeamRecordFields(""),
                                        fieldWithPath("games").type(JsonFieldType.ARRAY)
                                                .description("그 팀의 전체 경기. 예정, 진행 중인 경기도 포함하고 시작 시각 최신순이다. 삭제된 대회의 경기는 빠진다"),
                                        fieldWithPath("games[].gameId").type(JsonFieldType.NUMBER).description("경기 ID"),
                                        fieldWithPath("games[].gameName").type(JsonFieldType.STRING).description("경기 이름"),
                                        fieldWithPath("games[].startTime").type(JsonFieldType.STRING).description("경기 시작 시각"),
                                        fieldWithPath("games[].state").type(JsonFieldType.STRING).description("경기 상태 (SCHEDULED, PLAYING, FINISHED)"),
                                        fieldWithPath("games[].leagueId").type(JsonFieldType.NUMBER).description("경기가 속한 대회 ID"),
                                        fieldWithPath("games[].leagueName").type(JsonFieldType.STRING).description("경기가 속한 대회 이름"),
                                        fieldWithPath("games[].result").type(JsonFieldType.STRING)
                                                .description("이 팀 기준 결과 (WIN, DRAW, LOSE). 종료되어 결과가 정해진 경기만 채우고, 예정이거나 진행 중이면 null").optional(),
                                        fieldWithPath("games[].score").type(JsonFieldType.NUMBER).description("이 팀의 정규 점수"),
                                        fieldWithPath("games[].pkScore").type(JsonFieldType.NUMBER).description("이 팀의 승부차기 점수"),
                                        fieldWithPath("games[].opponent").type(JsonFieldType.OBJECT)
                                                .description("상대 팀 정보. 상대 팀 정보가 없는 경기는 null").optional(),
                                        fieldWithPath("games[].opponent.teamId").type(JsonFieldType.NUMBER).description("상대 팀 ID"),
                                        fieldWithPath("games[].opponent.name").type(JsonFieldType.STRING)
                                                .description("상대 팀 이름. 상대 팀이 삭제돼도 나온다. 팀 정보를 찾지 못하면 null").optional(),
                                        fieldWithPath("games[].opponent.logoImageUrl").type(JsonFieldType.STRING)
                                                .description("상대 팀 로고 이미지 URL. 상대 팀이 삭제돼도 나온다. 없으면 null").optional(),
                                        fieldWithPath("games[].opponent.score").type(JsonFieldType.NUMBER).description("상대 팀의 정규 점수"),
                                        fieldWithPath("games[].opponent.pkScore").type(JsonFieldType.NUMBER).description("상대 팀의 승부차기 점수"),
                                        fieldWithPath("players").type(JsonFieldType.ARRAY)
                                                .description("현재 소속 선수. 등번호 오름차순이고 등번호가 없으면 뒤, 같으면 이름순이다"),
                                        fieldWithPath("players[].playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                                        fieldWithPath("players[].teamPlayerId").type(JsonFieldType.NUMBER).description("팀선수 ID"),
                                        fieldWithPath("players[].name").type(JsonFieldType.STRING).description("선수 이름"),
                                        fieldWithPath("players[].jerseyNumber").type(JsonFieldType.NUMBER).description("선수 등번호. 없으면 null").optional(),
                                        fieldWithPath("players[].goalCount").type(JsonFieldType.NUMBER)
                                                .description("그 팀으로 뛴, 종료되어 결과가 정해진 경기 기준 득점 수. 농구는 득점한 점수의 합"),
                                        fieldWithPath("players[].assistCount").type(JsonFieldType.NUMBER).description("그 팀으로 뛴, 종료되어 결과가 정해진 경기 기준 도움 수")
                                )
                        )
                ));
    }

    private FieldDescriptor[] getTeamRecordFields(String prefix) {
        return new FieldDescriptor[]{
                fieldWithPath(prefix + "teamId").type(JsonFieldType.NUMBER).description("팀 ID"),
                fieldWithPath(prefix + "name").type(JsonFieldType.STRING).description("팀 이름"),
                fieldWithPath(prefix + "logoImageUrl").type(JsonFieldType.STRING).description("팀 로고 이미지 URL. 없으면 null").optional(),
                fieldWithPath(prefix + "unit").type(JsonFieldType.STRING).description("팀의 소속 단위"),
                fieldWithPath(prefix + "sportType").type(JsonFieldType.STRING).description("팀의 종목 (SOCCER, BASKETBALL)"),
                fieldWithPath(prefix + "record").type(JsonFieldType.OBJECT)
                        .description("전적. 종료되어 결과(승, 무, 패)가 정해진 경기만 집계하고, 대회 구분 없이 합산하며, 삭제된 대회의 경기는 뺀다"),
                fieldWithPath(prefix + "record.gameCount").type(JsonFieldType.NUMBER).description("집계된 경기 수"),
                fieldWithPath(prefix + "record.winCount").type(JsonFieldType.NUMBER).description("승 수"),
                fieldWithPath(prefix + "record.drawCount").type(JsonFieldType.NUMBER).description("무 수"),
                fieldWithPath(prefix + "record.loseCount").type(JsonFieldType.NUMBER).description("패 수"),
                fieldWithPath(prefix + "record.points").type(JsonFieldType.NUMBER)
                        .description("승점(승 3, 무 1, 패 0). 축구만 계산하고 농구는 null").optional(),
                fieldWithPath(prefix + "record.goalsFor").type(JsonFieldType.NUMBER).description("득점 합. 정규 점수만 세고 승부차기는 제외한다"),
                fieldWithPath(prefix + "record.goalsAgainst").type(JsonFieldType.NUMBER).description("실점 합. 정규 점수만 세고 승부차기는 제외한다"),
                fieldWithPath(prefix + "record.goalDifference").type(JsonFieldType.NUMBER).description("득실차(득점 합 - 실점 합)"),
                fieldWithPath(prefix + "recentResults").type(JsonFieldType.ARRAY)
                        .description("최근 결과. 종료된 경기를 최신순으로 최대 5개"),
                fieldWithPath(prefix + "recentResults[].gameId").type(JsonFieldType.NUMBER).description("경기 ID"),
                fieldWithPath(prefix + "recentResults[].result").type(JsonFieldType.STRING).description("이 팀 기준 결과 (WIN, DRAW, LOSE)"),
                fieldWithPath(prefix + "topScorer").type(JsonFieldType.OBJECT)
                        .description("팀 내 최다 득점 선수. 그 팀 라인업으로 뛴 기록이라 과거 소속 선수도 포함한다. 동점이면 이름 가나다순 한 명. 기록이 없으면 null").optional(),
                fieldWithPath(prefix + "topScorer.playerId").type(JsonFieldType.NUMBER).description("선수 ID").optional(),
                fieldWithPath(prefix + "topScorer.playerName").type(JsonFieldType.STRING).description("선수 이름").optional(),
                fieldWithPath(prefix + "topScorer.goalCount").type(JsonFieldType.NUMBER).description("득점 수. 농구는 득점한 점수의 합").optional(),
                fieldWithPath(prefix + "topAssister").type(JsonFieldType.OBJECT)
                        .description("팀 내 최다 도움 선수. 그 팀 라인업으로 뛴 기록이라 과거 소속 선수도 포함한다. 동점이면 이름 가나다순 한 명. 기록이 없으면 null").optional(),
                fieldWithPath(prefix + "topAssister.playerId").type(JsonFieldType.NUMBER).description("선수 ID").optional(),
                fieldWithPath(prefix + "topAssister.playerName").type(JsonFieldType.STRING).description("선수 이름").optional(),
                fieldWithPath(prefix + "topAssister.assistCount").type(JsonFieldType.NUMBER).description("도움 수").optional()
        };
    }

    private FieldDescriptor[] getTeamResponseFields(String prefix) {
        return new FieldDescriptor[]{
                fieldWithPath(prefix + "name").type(JsonFieldType.STRING).description("팀의 이름"),
                fieldWithPath(prefix + "logoImageUrl").type(JsonFieldType.STRING).description("팀의 로고 이미지 URL"),
                fieldWithPath(prefix + "unit").type(JsonFieldType.STRING).description("팀의 소속 단위"),
                fieldWithPath(prefix + "teamColor").type(JsonFieldType.STRING).description("팀의 대표 색상"),
                fieldWithPath(prefix + "sportType").type(JsonFieldType.STRING).description("팀의 종목 (SOCCER, BASKETBALL)")
        };
    }

    private FieldDescriptor[] getTeamDetailResponseFields(String prefix) {
        return new FieldDescriptor[]{
                fieldWithPath(prefix + "teamId").type(JsonFieldType.NUMBER).description("팀의 ID"),
                fieldWithPath(prefix + "name").type(JsonFieldType.STRING).description("팀의 이름"),
                fieldWithPath(prefix + "logoImageUrl").type(JsonFieldType.STRING).description("팀의 로고 이미지 URL"),
                fieldWithPath(prefix + "unit").type(JsonFieldType.STRING).description("팀의 소속 단위"),
                fieldWithPath(prefix + "teamColor").type(JsonFieldType.STRING).description("팀의 대표 색상"),
                fieldWithPath(prefix + "sportType").type(JsonFieldType.STRING).description("팀의 종목 (SOCCER, BASKETBALL)")
        };
    }

    private FieldDescriptor[] getTeamTopScorerFields(String prefix) {
        return new FieldDescriptor[]{
                fieldWithPath(prefix + "playerId").type(JsonFieldType.NUMBER).description("선수 ID"),
                fieldWithPath(prefix + "admissionYear").type(JsonFieldType.STRING).description("선수 입학년도"),
                fieldWithPath(prefix + "rank").type(JsonFieldType.NUMBER).description("선수의 팀 내 득점 순위"),
                fieldWithPath(prefix + "playerName").type(JsonFieldType.STRING).description("선수 이름"),
                fieldWithPath(prefix + "totalGoals").type(JsonFieldType.NUMBER).description("선수가 득점한 총 골 개수")
        };
    }

    private FieldDescriptor[] getTrophyFields(String prefix) {
        return new FieldDescriptor[]{
                fieldWithPath(prefix + "leagueId").type(JsonFieldType.NUMBER).description("리그 ID"),
                fieldWithPath(prefix + "leagueName").type(JsonFieldType.STRING).description("리그의 이름"),
                fieldWithPath(prefix + "trophyType").type(JsonFieldType.STRING).description("트로피 종류 (우승, 준우승)")
        };
    }

    private FieldDescriptor[] getGameDetailResponseFields(String prefix) {
        return combineFields(
                fieldWithPath(prefix + "gameId").type(JsonFieldType.NUMBER).description("게임의 ID"),
                fieldWithPath(prefix + "leagueId").type(JsonFieldType.NUMBER).description("이 경기가 소속된 리그 id"),
                fieldWithPath(prefix + "leagueName").type(JsonFieldType.STRING).description("이 경기가 소속된 리그 이름"),
                fieldWithPath(prefix + "startTime").type(JsonFieldType.STRING).description("경기 시작 시간"),
                fieldWithPath(prefix + "videoId").type(JsonFieldType.STRING).description("경기 영상 URL"),
                fieldWithPath(prefix + "gameQuarter").type(JsonFieldType.OBJECT).description("현재 쿼터"),
                fieldWithPath(prefix + "gameQuarter.key").type(JsonFieldType.STRING).description("쿼터 키"),
                fieldWithPath(prefix + "gameQuarter.label").type(JsonFieldType.STRING).description("쿼터 표시명"),
                fieldWithPath(prefix + "gameName").type(JsonFieldType.STRING).description("경기 이름"),
                fieldWithPath(prefix + "state").type(JsonFieldType.STRING).description("경기 상태 (SCHEDULED, PLAYING, FINISHED)"),
                fieldWithPath(prefix + "round").type(JsonFieldType.NUMBER).description("현재 라운드"),
                fieldWithPath(prefix + "thirdPlaceMatch").type(JsonFieldType.BOOLEAN)
                        .description("3·4위전 여부. 3·4위전과 결승은 참가 팀 수가 같아 round 값이 둘 다 2 라, 이 값으로 구분한다"),
                fieldWithPath(prefix + "isPkTaken").type(JsonFieldType.BOOLEAN).description("승부차기 진행 여부"),

                fieldWithPath(prefix + "gameTeams").type(JsonFieldType.ARRAY).description("경기에 참여하는 두 팀의 정보"),
                fieldWithPath(prefix + "gameTeams[].gameTeamId").type(JsonFieldType.NUMBER).description("경기 팀의 ID"),
                fieldWithPath(prefix + "gameTeams[].teamId").type(JsonFieldType.NUMBER).description("팀 원본 ID. GET /leagues/{leagueId}/teams 의 teamId 와 같다"),
                fieldWithPath(prefix + "gameTeams[].gameTeamName").type(JsonFieldType.STRING).description("경기 팀의 이름"),
                fieldWithPath(prefix + "gameTeams[].logoImageUrl").type(JsonFieldType.STRING).description("경기 팀의 로고 이미지 URL"),
                fieldWithPath(prefix + "gameTeams[].score").type(JsonFieldType.NUMBER).description("경기 팀의 점수"),
                fieldWithPath(prefix + "gameTeams[].pkScore").type(JsonFieldType.NUMBER).description("경기 팀의 승부차기 점수"),
                fieldWithPath(prefix + "gameTeams[].teamColor").type(JsonFieldType.STRING).description("경기 팀의 팀컬러")
                );
    }

    private FieldDescriptor[] combineFields(Object... descriptors) {
        return Stream.of(descriptors)
                .flatMap(desc -> {
                    if (desc instanceof FieldDescriptor[]) {
                        return Arrays.stream((FieldDescriptor[]) desc);
                    } else {
                        return Stream.of((FieldDescriptor) desc);
                    }
                })
                .toArray(FieldDescriptor[]::new);
    }

}
