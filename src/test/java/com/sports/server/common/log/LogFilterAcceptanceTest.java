package com.sports.server.common.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.sports.server.support.AcceptanceTest;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LogFilterAcceptanceTest extends AcceptanceTest {

    @Autowired
    private MeterRegistry meterRegistry;

    @ParameterizedTest
    @ValueSource(strings = {"=phpinfo", "name=%FF%"})
    void 파라미터_형식이_잘못된_요청은_서버_오류로_기록하지_않고_400을_반환한다(String query, CapturedOutput output)
            throws IOException {
        // given
        long serverErrors = requestCount("500");
        long badRequests = requestCount("400");

        // when
        int status = get(query);

        // then
        assertAll(
                () -> assertThat(status).isEqualTo(400),
                () -> assertThat(requestCount("500")).isEqualTo(serverErrors),
                () -> assertThat(requestCount("400")).isEqualTo(badRequests + 1),
                () -> assertThat(output.getAll()).doesNotContain("ERROR")
        );
    }

    @Test
    void 파라미터_형식이_올바른_요청은_그대로_처리한다() throws IOException {
        assertThat(get("name=a&empty=")).isEqualTo(200);
    }

    private long requestCount(String status) {
        return meterRegistry.find("http.server.requests").tag("status", status).timers().stream()
                .mapToLong(Timer::count)
                .sum();
    }

    // HTTP 클라이언트는 깨진 쿼리를 고치거나 거부하므로 소켓에 그대로 쓴다
    private int get(String query) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            String request = "GET /organizations?" + query + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n";
            socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            String statusLine = new BufferedReader(new InputStreamReader(socket.getInputStream())).readLine();
            return Integer.parseInt(statusLine.split(" ")[1]);
        }
    }
}
