package com.sports.server.common.exception;

public class ExceptionMessages {


    // Timeline 관련
    public static final String INVALID_RECORDED_AT = "시간은 0 이상이어야 합니다.";

    // Quarter 관련
    public static final String QUARTER_NOT_FOUND_BY_NAME = "해당 쿼터 이름이 존재하지 않습니다: %s";

    // Player 관련
    public static final String INVALID_PLAYER_SUBSTITUTION = "다른 팀의 선수끼리 교체할 수 없습니다.";
    public static final String REPLACEMENT_ORIGIN_NOT_IN_GAME = "이미 코트에 없는 선수는 교체할 수 없습니다.";
    public static final String REPLACEMENT_TARGET_ALREADY_IN_GAME = "이미 코트에 있는 선수는 교체 투입할 수 없습니다.";
    public static final String INVALID_ASSIST_PLAYER = "어시스트 선수는 득점 선수와 같은 팀이어야 하며, 본인일 수 없습니다.";
    public static final String INVALID_FREE_THROW_ASSIST = "농구 자유투 득점에는 어시스트를 기록할 수 없습니다.";
    public static final String SCORER_NOT_PLAYING = "출전 중인 선수만 득점을 기록할 수 있습니다.";
    public static final String ASSIST_PLAYER_NOT_PLAYING = "출전 중인 선수만 어시스트를 기록할 수 있습니다.";
    public static final String OWN_GOAL_SCORER_NOT_PLAYING = "출전 중인 선수만 자책골을 기록할 수 있습니다.";
    // 승부차기뿐 아니라 경기 시작 전·경기 종료 쿼터도 이 검증에 걸린다. 규칙을 그대로 알려준다
    public static final String INVALID_OWN_GOAL_QUARTER = "자책골은 전반전·후반전·연장전에만 기록할 수 있습니다.";
    public static final String INVALID_OWN_GOAL_PLAYER = "자책골 선수는 요청한 팀 소속이어야 합니다.";

    // CheerTalk 관련
    public static final String CHEERTALK_SERIALIZATION_FAILED = "CheerTalk을 JSON으로 변환하는데 실패했습니다.";
    public static final String CHEERTALK_DESERIALIZATION_FAILED = "JSON을 CheerTalk으로 변환하는데 실패했습니다.";

    // Log Filter 관련
    public static final String LOG_FILTER_ERROR = "요청 처리 중 오류가 발생했습니다.";

    // Player 관련
    public static final String PLAYER_STUDENT_NUMBER_DUPLICATE = "이미 존재하는 학번입니다.";
    public static final String PLAYER_STUDENT_NUMBER_INVALID = "학번은 %d자리 숫자여야 합니다.";
    public static final String PLAYER_STUDENT_NUMBER_INVALID_RANGE = "학번은 9자리 또는 10자리 숫자여야 합니다.";

    // League 관련
    public static final String LEAGUE_ROUND_EXCEEDS_MAX = "최대 라운드보다 더 큰 라운드의 경기를 등록할 수 없습니다.";

    // GameTeam 관련
    public static final String GAME_TEAM_INVALID_CHEER_COUNT_RANGE = "잘못된 범위의 응원 요청 횟수입니다.";
    public static final String GAME_TEAM_CHEER_COUNT_LIMIT_EXCEEDED = "총 응원 횟수가 한계에 도달했습니다.";
    public static final String GAME_TEAM_PLAYER_NOT_IN_TEAM = "해당 게임팀에 속하지 않는 선수입니다.";

    // LineupPlayer 관련
    public static final String LINEUP_PLAYER_ALREADY_STARTER = "이미 선발로 등록된 선수입니다.";
    public static final String LINEUP_PLAYER_ALREADY_CANDIDATE = "이미 후보로 등록된 선수입니다.";
    public static final String LINEUP_PLAYER_ALREADY_CAPTAIN = "이미 주장으로 등록된 선수입니다.";
    public static final String LINEUP_PLAYER_NOT_CAPTAIN = "해당 선수는 주장이 아닙니다.";

    // GameService 관련
    public static final String GAME_SERVICE_DUPLICATE_PLAYER_IDS = "요청에 중복된 선수 ID가 포함되어 있습니다.";

    // CheerTalkService 관련
    public static final String CHEER_TALK_NOT_IN_LEAGUE = "해당 대회에 속하지 않는 응원톡입니다";
    public static final String CHEER_TALK_GAME_TEAM_NOT_FOUND = "존재하지 않는 팀에 대한 응원톡 등록 요청입니다";

}
