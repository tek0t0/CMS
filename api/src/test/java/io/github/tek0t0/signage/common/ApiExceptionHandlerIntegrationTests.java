package io.github.tek0t0.signage.common;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;
import static org.assertj.core.api.Assertions.assertThat;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(ProbeController.class)
// Error handling and pagination only: security filters are off here (they are tested in the security module).
@AutoConfigureMockMvc(addFilters = false)
class ApiExceptionHandlerIntegrationTests {

    // Every response is validated against the probe contract (error responses = the real contract's).
    private static final OpenApiInteractionValidator CONTRACT = ProbeContract.VALIDATOR;

    @Autowired
    MockMvcTester mvc;

    @Test
    void missingResourceReturnsNotFoundProblem() {
        MvcTestResult result = mvc.get().uri("/probe/items/1").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.NOT_FOUND)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("NOT_FOUND");
        assertThat(result).matches(openApi().isValid(CONTRACT));
    }

    @Test
    void invalidBodyReturnsValidationFailedWithFieldErrors() {
        MvcTestResult result = mvc.post()
                .uri("/probe/validated")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name": "", "count": 0}
                    """)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.errors[*].field")
                .asArray()
                .containsExactlyInAnyOrder("name", "count");
        assertThat(result).bodyText().doesNotContain("rejectedValue");
        assertThat(result).matches(openApi().isValid(CONTRACT));
    }

    @Test
    void malformedJsonReturnsValidationFailed() {
        MvcTestResult result = mvc.post()
                .uri("/probe/validated")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {not json"
                    """)
                .exchange();
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
        assertThat(result).matches(openApi().isValid(CONTRACT));
    }

    @Test
    void notFoundBodyIsIdenticalForMissingAndForeignResources() throws Exception {
        // The probe throws the same NotFoundException for both ids, as a service will for
        // "does not exist" and "belongs to another organization" (BR-1).
        MvcTestResult missing = mvc.get().uri("/probe/items/missing").exchange();
        MvcTestResult foreign = mvc.get().uri("/probe/items/foreign").exchange();

        assertNotFoundProblem(missing);
        assertNotFoundProblem(foreign);
        assertThat(missing.getResponse().getContentAsString())
                .isEqualTo(foreign.getResponse().getContentAsString());
    }

    @Test
    void unknownPathReturnsNotFoundProblemWithCode() {
        // Spring's own exceptions (here NoResourceFoundException) reach the handler without a body.
        MvcTestResult result = mvc.get().uri("/probe/does-not-exist").exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void unsupportedMethodReturnsProblemWithCode() {
        MvcTestResult result = mvc.delete().uri("/probe/items/1").exchange();

        assertThat(result).hasStatus(HttpStatus.METHOD_NOT_ALLOWED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("VALIDATION_FAILED");
    }

    @Test
    void unexpectedExceptionReturnsInternalErrorWithoutDetails() {
        MvcTestResult result = mvc.get().uri("/probe/failure").exchange();

        assertThat(result)
                .hasStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INTERNAL_ERROR");
        assertThat(result).bodyText().doesNotContain("internal detail");
        assertThat(result).matches(openApi().isValid(CONTRACT));
    }

    // Spring omits "type" when it is the default about:blank, and sets no "instance" for our handlers.
    private static void assertNotFoundProblem(MvcTestResult result) {
        assertThat(result).hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Not Found");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo(404);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("The requested resource was not found.");
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
        assertThat(result).matches(openApi().isValid(CONTRACT));
    }
}
