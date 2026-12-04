package io.github.tek0t0.signage.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import io.github.tek0t0.signage.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * A token the decoder rejects (bad signature, wrong issuer or audience, expired): 401 Problem Details, and
 * the token never reaches the log. The decoder is mocked, so no Keycloak is needed; the real decoder's
 * issuer and audience checks are verified against the local Keycloak (see F-08 Outcome).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class InvalidTokenIntegrationTests {

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @Test
    void rejectedTokenIsUnauthenticatedAndNeverLogged(CapturedOutput output) {
        given(jwtDecoder.decode(anyString())).willThrow(new BadJwtException("The aud claim is not valid"));

        MvcTestResult result = mvc.get()
                .uri("/v1/admin/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer SECRET-ACCESS-TOKEN")
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHENTICATED");
        assertThat(result.getResponse().getHeader(HttpHeaders.WWW_AUTHENTICATE)).contains("invalid_token");
        assertThat(result).bodyText().doesNotContain("aud claim");
        assertThat(output).doesNotContain("SECRET-ACCESS-TOKEN");
    }
}
