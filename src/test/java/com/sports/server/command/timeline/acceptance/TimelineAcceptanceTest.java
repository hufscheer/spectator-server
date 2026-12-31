package com.sports.server.command.timeline.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import com.sports.server.command.league.domain.BasketballQuarter;
import com.sports.server.command.timeline.domain.BasketballScore;
import com.sports.server.command.timeline.domain.GameProgressType;
import com.sports.server.command.league.domain.SportType;
import com.sports.server.common.exception.ExceptionMessages;
import com.sports.server.command.league.domain.CommonQuarter;
import com.sports.server.command.league.domain.SoccerQuarter;
import com.sports.server.command.timeline.domain.WarningCardType;
import com.sports.server.command.timeline.dto.TimelineRequest;
import com.sports.server.support.AcceptanceTest;
import io.restassured.RestAssured;
import io.restassured.response.ExtractableResponse;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;

@Sql(scripts = "/timeline-fixture.sql")
public class TimelineAcceptanceTest extends AcceptanceTest {
    private final Long gameId = 1L;
    private final Long team1Id = 1L;
    private final Long team1PlayerId = 1L;

    @BeforeEach
    void configureAuth() {
        configureMockJwtForEmail(MOCK_EMAIL);
    }

    @Test
    void 득점_타임라인을_생성한다() {
        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                team1PlayerId,
                3,
                null,
                null
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 어시스트와_함께_득점_타임라인을_생성한다() {
        // given
        long assistPlayerId = 4L; // 팀1 출전 중인 선수

        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                team1PlayerId,
                3,
                assistPlayerId,
                null
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 출전_중이_아닌_선수의_득점_요청은_400을_반환한다() {
        // given: 5번 선수는 CANDIDATE (isPlaying = false)
        long candidatePlayerId = 5L;

        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                candidatePlayerId,
                3,
                null,
                null
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.jsonPath().getString("message"))
                .isEqualTo(ExceptionMessages.SCORER_NOT_PLAYING);
    }

    @Test
    void 출전_중이_아닌_선수를_어시스트로_등록하면_400을_반환한다() {
        // given: 2번 선수는 isPlaying = false
        long benchAssistPlayerId = 2L;

        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                team1PlayerId,
                3,
                benchAssistPlayerId,
                null
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.jsonPath().getString("message"))
                .isEqualTo(ExceptionMessages.ASSIST_PLAYER_NOT_PLAYING);
    }

    @Test
    void 출전_중이_아닌_선수의_자책골_요청은_400을_반환한다() {
        // given: 5번 선수는 CANDIDATE (isPlaying = false)
        long candidatePlayerId = 5L;

        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.SECOND_HALF.name(),
                candidatePlayerId,
                3,
                null,
                true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.jsonPath().getString("message"))
                .isEqualTo(ExceptionMessages.OWN_GOAL_SCORER_NOT_PLAYING);
    }

    @Test
    void 자책골_타임라인을_생성한다() {
        // given
        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.SECOND_HALF.name(),
                team1PlayerId,
                3,
                null,
                true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 요청한_팀과_다른_팀_선수를_자책골_선수로_등록하면_400을_반환한다() {
        // given
        long team2PlayerId = 6L; // 팀2 소속 선수 (팀1 자책골 타임라인에 등록 시도)

        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.SECOND_HALF.name(),
                team2PlayerId,
                3,
                null,
                true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
    }

    @Test
    void 승부차기에서_자책골_타임라인을_등록하면_400을_반환한다() {
        // given
        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.PENALTY_SHOOTOUT.name(),
                team1PlayerId,
                3,
                null,
                true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.jsonPath().getString("message"))
                .isEqualTo(ExceptionMessages.INVALID_OWN_GOAL_QUARTER);
    }

    /**
     * 승부차기 전용 문구를 쓰면 경기 시작 전에도 "승부차기에서 기록할 수 없습니다" 가 나간다.
     */
    @Test
    void 경기_시작_전_쿼터에_자책골_타임라인을_등록하면_400을_반환한다() {
        // given
        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, CommonQuarter.PRE_GAME.name(),
                team1PlayerId,
                0,
                null,
                true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(response.jsonPath().getString("message"))
                .isEqualTo(ExceptionMessages.INVALID_OWN_GOAL_QUARTER);
    }

    @Test
    void 다른_팀_선수를_어시스트로_등록하면_400을_반환한다() {
        // given
        long team2PlayerId = 6L; // 팀2 소속 선수 (팀1 득점 타임라인에 어시스트로 등록 시도)

        TimelineRequest.RegisterSoccerScore request = new TimelineRequest.RegisterSoccerScore(
                team1Id, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                team1PlayerId,
                3,
                team2PlayerId,
                null
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.BAD_REQUEST.value());
    }

    @Test
    void 교체_타임라인을_생성한다() {
        // given
        long replacedPlayerId = 2L;
        TimelineRequest.RegisterReplacement request = new TimelineRequest.RegisterReplacement(
                team1Id, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                team1PlayerId,
                replacedPlayerId,
                10,
                null
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/replacement", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 진행_타임라인을_생성한다() {
        // given
        long preGameId = 4L;
        TimelineRequest.RegisterProgress request = new TimelineRequest.RegisterProgress(
                0, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                GameProgressType.QUARTER_START
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/progress", preGameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 승부차기_타임라인을_생성한다() {
        // given
        TimelineRequest.RegisterPk request = new TimelineRequest.RegisterPk(
                10, SportType.SOCCER, SoccerQuarter.PENALTY_SHOOTOUT.name(),
                team1Id,
                team1PlayerId,
                true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/pk", gameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 농구_교체_타임라인을_생성한다() {
        // given
        long basketballGameId = 5L;
        long basketballTeamId = 7L;

        TimelineRequest.RegisterReplacement request = new TimelineRequest.RegisterReplacement(
                basketballTeamId, SportType.BASKETBALL, BasketballQuarter.FIRST_QUARTER.name(),
                17L, 21L, 10, true
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/replacement", basketballGameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 파울_타임라인을_생성한다() {
        // given
        long basketballGameId = 5L;
        long basketballTeamId = 7L;
        long basketballPlayerId = 17L;

        TimelineRequest.RegisterFoul request = new TimelineRequest.RegisterFoul(
                10, SportType.BASKETBALL, BasketballQuarter.FIRST_QUARTER.name(),
                basketballTeamId, basketballPlayerId
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/foul", basketballGameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 농구_3점_득점_타임라인을_생성한다() {
        // given
        long basketballGameId = 5L;
        long basketballTeamAId = 7L;
        long basketballPlayerAId = 17L;

        TimelineRequest.RegisterBasketballScore request = new TimelineRequest.RegisterBasketballScore(
                basketballTeamAId, SportType.BASKETBALL, BasketballQuarter.FIRST_QUARTER.name(),
                basketballPlayerAId, 10, null, 3
        );

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/score", basketballGameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void 쿼터별_득점을_조회한다() {
        // given: 5번 경기(농구)는 fixture에 1쿼터 종료 데이터가 있음
        long basketballGameId = 5L;

        // when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .get("/games/{gameId}/quarter-scores", basketballGameId)
                .then().log().all()
                .extract();

        // then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
    }

    @Test
    void 경고카드_타임라인을_생성한다(){
        //given
        TimelineRequest.RegisterWarningCard request = new TimelineRequest.RegisterWarningCard(
                10, SportType.SOCCER, SoccerQuarter.FIRST_HALF.name(),
                team1Id,
                team1PlayerId,
                WarningCardType.YELLOW
        );

        //when
        ExtractableResponse<Response> response = RestAssured.given().log().all()
                .when()
                .cookie(COOKIE_NAME, mockToken)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(request)
                .post("/games/{gameId}/timelines/warning-card", gameId)
                .then().log().all()
                .extract();

        //then
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value());
    }
}
