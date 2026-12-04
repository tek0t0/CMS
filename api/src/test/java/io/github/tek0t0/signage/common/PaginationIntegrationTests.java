package io.github.tek0t0.signage.common;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(ProbeController.class)
// Error handling and pagination only: security filters are off here (they are tested in the security module).
@AutoConfigureMockMvc(addFilters = false)
class PaginationIntegrationTests {

    @Autowired
    MockMvcTester mvc;

    @Test
    void pageSizeAboveMaximumIsCappedAt100() {
        MvcTestResult result = mvc.get().uri("/probe/page?size=500").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.page.size").isEqualTo(100);
        assertThat(result).matches(openApi().isValid(ProbeContract.VALIDATOR));
    }

    @Test
    void pageSizeDefaultsTo20() {
        MvcTestResult result = mvc.get().uri("/probe/page").exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.page.size").isEqualTo(20);
        assertThat(result).bodyJson().extractingPath("$.page.number").isEqualTo(0);
        assertThat(result).matches(openApi().isValid(ProbeContract.VALIDATOR));
    }

    @Test
    void listResponseHasContentAndPageMetadata() {
        MvcTestResult result = mvc.get().uri("/probe/page?page=0&size=10").exchange();

        assertThat(result).bodyJson().extractingPath("$.content").asArray().containsExactly("first", "second");
        assertThat(result).bodyJson().extractingPath("$.page.totalElements").isEqualTo(2);
        assertThat(result).bodyJson().extractingPath("$.page.totalPages").isEqualTo(1);
        assertThat(result).matches(openApi().isValid(ProbeContract.VALIDATOR));
    }
}
