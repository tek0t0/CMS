package io.github.tek0t0.signage.security;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.tek0t0.signage.TestcontainersConfiguration;
import io.github.tek0t0.signage.security.TenantFixture.TestUser;
import io.github.tek0t0.signage.security.TenantFixture.TwoOrganizations;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** The role matrix (overview, section F) against {@link RoleProbeController}. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TenantFixture.class})
class RoleMatrixIntegrationTests {

    private static final String READ = "/v1/admin/role-probe/read";
    private static final String OPERATE = "/v1/admin/role-probe/operate";
    private static final String ADMINISTER = "/v1/admin/role-probe/administer";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    TenantFixture fixture;

    TwoOrganizations orgs;

    @BeforeEach
    void createOrganizations() {
        orgs = fixture.createTwoOrganizations();
    }

    @Test
    void viewerCanReadButNotWrite() {
        assertThat(get(READ, orgs.viewerA())).hasStatus(HttpStatus.NO_CONTENT);
        assertForbidden(post(OPERATE, orgs.viewerA()));
        assertForbidden(post(ADMINISTER, orgs.viewerA()));
    }

    @Test
    void operatorCanOperateButNotAdminister() {
        assertThat(get(READ, orgs.operatorA())).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(post(OPERATE, orgs.operatorA())).hasStatus(HttpStatus.NO_CONTENT);
        assertForbidden(post(ADMINISTER, orgs.operatorA()));
    }

    @Test
    void orgAdminCanDoEverything() {
        // Role hierarchy: ORG_ADMIN includes OPERATOR and VIEWER.
        assertThat(get(READ, orgs.adminA())).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(post(OPERATE, orgs.adminA())).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(post(ADMINISTER, orgs.adminA())).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void userWithoutOrganizationCannotUseAdminEndpoints() {
        // Authenticated, but never provisioned: only GET /v1/admin/me is open to them.
        assertForbidden(get(READ, fixture.newUnprovisionedUser()));
    }

    @Test
    void requestsWithoutTokenAreUnauthenticated() {
        assertUnauthenticated(mvc.get().uri(READ).exchange());
        assertUnauthenticated(mvc.post().uri(OPERATE).exchange());
    }

    @Test
    void pathsOutsideTheAdminApiAreDenied() {
        // The player API gets its own device-token security later; until then, nothing else is open.
        assertForbidden(mvc.get()
                .uri("/v1/player/playlist")
                .with(fixture.as(orgs.adminA()))
                .exchange());
        assertUnauthenticated(mvc.get().uri("/v1/player/playlist").exchange());
    }

    @Test
    void healthIsPublic() {
        assertThat(mvc.get().uri("/actuator/health").exchange()).hasStatus(HttpStatus.OK);
    }

    private MvcTestResult get(String uri, TestUser user) {
        return mvc.get().uri(uri).with(fixture.as(user)).exchange();
    }

    private MvcTestResult post(String uri, TestUser user) {
        return mvc.post().uri(uri).with(fixture.as(user)).exchange();
    }

    private static void assertForbidden(MvcTestResult result) {
        assertThat(result).hasStatus(HttpStatus.FORBIDDEN).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
    }

    private static void assertUnauthenticated(MvcTestResult result) {
        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHENTICATED");
        assertThat(result.getResponse().getHeader(HttpHeaders.WWW_AUTHENTICATE)).startsWith("Bearer");
    }
}
