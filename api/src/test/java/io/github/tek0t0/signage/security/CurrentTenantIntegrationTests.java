package io.github.tek0t0.signage.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.tek0t0.signage.TestcontainersConfiguration;
import io.github.tek0t0.signage.security.TenantFixture.TestUser;
import io.github.tek0t0.signage.security.TenantFixture.TwoOrganizations;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@SpringBootTest
@Import({TestcontainersConfiguration.class, TenantFixture.class})
class CurrentTenantIntegrationTests {

    @Autowired
    CurrentTenant currentTenant;

    @Autowired
    TenantFixture fixture;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesTheOrganizationOfTheAuthenticatedUser() {
        TwoOrganizations orgs = fixture.createTwoOrganizations();

        authenticateAs(orgs.operatorA());
        assertThat(currentTenant.organizationId()).isEqualTo(orgs.organizationA());
        assertThat(currentTenant.userId()).isEqualTo(orgs.operatorA().subject());

        authenticateAs(orgs.adminB());
        assertThat(currentTenant.organizationId()).isEqualTo(orgs.organizationB());
    }

    @Test
    void userWithoutOrganizationHasNoTenant() {
        authenticateAs(fixture.newUnprovisionedUser());

        assertThatThrownBy(currentTenant::organizationId).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void anonymousCallerHasNoTenant() {
        assertThatThrownBy(currentTenant::organizationId).isInstanceOf(AccessDeniedException.class);
    }

    private static void authenticateAs(TestUser user) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(user.subject())
                .issuedAt(Instant.parse("2026-12-04T10:00:00Z"))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
