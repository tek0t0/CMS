package io.github.tek0t0.signage.organization;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.jayway.jsonpath.JsonPath;
import io.github.tek0t0.signage.ApiContract;
import io.github.tek0t0.signage.TestcontainersConfiguration;
import io.github.tek0t0.signage.security.TenantFixture;
import io.github.tek0t0.signage.security.TenantFixture.TestUser;
import io.github.tek0t0.signage.security.TenantFixture.TwoOrganizations;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, TenantFixture.class})
class MeIntegrationTests {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    TenantFixture fixture;

    @Autowired
    JdbcClient jdbcClient;

    @Test
    void firstCallProvisionsOrganizationWithAdminMembershipAndFreeSubscription() {
        TestUser newUser = fixture.newUnprovisionedUser();

        MvcTestResult result =
                mvc.get().uri("/v1/admin/me").with(fixture.as(newUser)).exchange();

        assertThat(result).hasStatus(HttpStatus.OK);
        assertThat(result).bodyJson().extractingPath("$.user.id").isEqualTo(newUser.subject());
        assertThat(result).bodyJson().extractingPath("$.user.email").isEqualTo(newUser.email());
        assertThat(result).bodyJson().extractingPath("$.role").isEqualTo("ORG_ADMIN");
        assertThat(result).bodyJson().extractingPath("$.plan.code").isEqualTo("FREE");
        assertThat(result).bodyJson().extractingPath("$.organization.timeZone").isEqualTo("UTC");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.organization.name")
                .isEqualTo(newUser.subject() + "'s organization");
        assertThat(result).matches(openApi().isValid(ApiContract.VALIDATOR));

        assertThat(membershipsOf(newUser)).isEqualTo(1);
        assertThat(subscriptionsToFreeOf(newUser)).isEqualTo(1);
    }

    @Test
    void repeatedCallsReturnTheSameOrganization() throws Exception {
        TestUser newUser = fixture.newUnprovisionedUser();

        String first = organizationIdFrom(
                mvc.get().uri("/v1/admin/me").with(fixture.as(newUser)).exchange());
        String second = organizationIdFrom(
                mvc.get().uri("/v1/admin/me").with(fixture.as(newUser)).exchange());

        assertThat(second).isEqualTo(first);
        assertThat(membershipsOf(newUser)).isEqualTo(1);
    }

    @Test
    void unverifiedEmailIsRejectedAndNothingIsProvisioned() {
        TestUser newUser = fixture.newUnprovisionedUser();

        MvcTestResult result = mvc.get()
                .uri("/v1/admin/me")
                .with(jwt().jwt(token -> token.subject(newUser.subject())
                        .claim("email", newUser.email())
                        .claim("email_verified", false)))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("EMAIL_NOT_VERIFIED");
        assertThat(result).matches(openApi().isValid(ApiContract.VALIDATOR));
        assertThat(membershipsOf(newUser)).isZero();
    }

    @Test
    void requestWithoutTokenIsUnauthenticated() {
        MvcTestResult result = mvc.get().uri("/v1/admin/me").exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result.getResponse().getHeader(HttpHeaders.WWW_AUTHENTICATE)).startsWith("Bearer");
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHENTICATED");
        assertThat(result).matches(openApi().isValid(ApiContract.VALIDATOR));
    }

    @Test
    void eachUserSeesOnlyTheirOwnOrganization() throws Exception {
        // BR-1: the organization comes from the token's subject, never from the request.
        TwoOrganizations orgs = fixture.createTwoOrganizations();

        MvcTestResult viewerOfA =
                mvc.get().uri("/v1/admin/me").with(fixture.as(orgs.viewerA())).exchange();
        MvcTestResult adminOfB =
                mvc.get().uri("/v1/admin/me").with(fixture.as(orgs.adminB())).exchange();

        assertThat(organizationIdFrom(viewerOfA)).isEqualTo(orgs.organizationA().toString());
        assertThat(viewerOfA).bodyJson().extractingPath("$.role").isEqualTo("VIEWER");
        assertThat(organizationIdFrom(adminOfB)).isEqualTo(orgs.organizationB().toString());
        assertThat(adminOfB).bodyJson().extractingPath("$.role").isEqualTo("ORG_ADMIN");
    }

    private static String organizationIdFrom(MvcTestResult result) throws Exception {
        assertThat(result).hasStatus(HttpStatus.OK);
        return JsonPath.read(result.getResponse().getContentAsString(), "$.organization.id");
    }

    private long membershipsOf(TestUser user) {
        return jdbcClient
                .sql("SELECT count(*) FROM membership WHERE external_user_id = :subject AND role = 'ORG_ADMIN'")
                .param("subject", user.subject())
                .query(Long.class)
                .single();
    }

    private long subscriptionsToFreeOf(TestUser user) {
        return jdbcClient
                .sql("""
                        SELECT count(*)
                        FROM subscription s
                        JOIN membership m ON m.organization_id = s.organization_id
                        JOIN plan p ON p.id = s.plan_id
                        WHERE m.external_user_id = :subject AND p.code = 'FREE' AND s.status = 'ACTIVE'
                        """)
                .param("subject", user.subject())
                .query(Long.class)
                .single();
    }
}
