package io.github.tek0t0.signage.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.context.WebApplicationContext;

@WebMvcTest(ProbeController.class)
@ExtendWith(OutputCaptureExtension.class)
class LoggingIntegrationTests {

    MockMvcTester mvc;

    /**
     * Only the request-ID filter runs: the slice's default security would reject the probe requests. That
     * tokens in rejected requests stay out of the log with the real security chain is tested by
     * {@code security.InvalidTokenIntegrationTests}.
     */
    @BeforeEach
    void setUp(@Autowired WebApplicationContext context, @Autowired RequestIdFilter requestIdFilter) {
        mvc = MockMvcTester.from(
                context, builder -> builder.addFilters(requestIdFilter).build());
    }

    @Test
    void everyResponseCarriesAFreshRequestId() {
        String first = requestIdOf(mvc.get().uri("/probe/items/1").exchange());
        String second = requestIdOf(mvc.get().uri("/probe/items/1").exchange());

        assertThat(UUID.fromString(first)).isNotNull();
        assertThat(second).isNotEqualTo(first);
    }

    @Test
    void incomingRequestIdIsIgnored() {
        MvcTestResult result = mvc.get()
                .uri("/probe/items/1")
                .header(RequestIdFilter.HEADER, "client-chosen-id")
                .exchange();

        assertThat(requestIdOf(result)).isNotEqualTo("client-chosen-id");
    }

    @Test
    void errorLogLineCarriesTheRequestId(CapturedOutput output) {
        String requestId = requestIdOf(mvc.get().uri("/probe/failure").exchange());

        assertThat(output).contains("[" + requestId + "]").contains("Unhandled exception on GET /probe/failure");
    }

    @Test
    void activationCodesAndTokensInRequestsNeverReachTheLog(CapturedOutput output) {
        // A token in the Authorization header and an activation code in the query string of a request
        // that fails with a logged 500.
        mvc.get()
                .uri("/probe/failure?activationCode=SECRET-QUERY-CODE")
                .header(HttpHeaders.AUTHORIZATION, "Bearer SECRET-DEVICE-TOKEN")
                .exchange();
        // Secrets inside request bodies that fail to parse or bind (exception messages quote the input).
        postJson("{\"name\": \"SECRET-IN-BROKEN-JSON");
        postJson("{\"name\": \"ok\", \"count\": \"SECRET-WRONG-TYPE\"}");
        postJson("{\"name\": \"SECRET-IN-INVALID-BODY\", \"count\": 0}");

        assertThat(output).contains("Unhandled exception").doesNotContain("SECRET");
    }

    private void postJson(String body) {
        mvc.post()
                .uri("/probe/validated")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    private static String requestIdOf(MvcTestResult result) {
        String requestId = result.getResponse().getHeader(RequestIdFilter.HEADER);
        assertThat(requestId).isNotBlank();
        return requestId;
    }
}
