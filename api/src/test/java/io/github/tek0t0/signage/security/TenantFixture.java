package io.github.tek0t0.signage.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import io.github.tek0t0.signage.organization.Role;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Two-organization test fixture, reused by every feature that adds tenant data. Import it with
 * {@code @Import(TenantFixture.class)} in a {@code @SpringBootTest} with Testcontainers.
 *
 * <p>Each call creates fresh organizations and users (random ids), so tests stay independent without
 * cleaning the shared database. {@link #as(TestUser)} authenticates a MockMvc request as a user: it builds
 * the token claims and maps them through the application's real authorities converter (membership →
 * role), so role checks behave as in production.
 *
 * <pre>{@code
 * TwoOrganizations orgs = fixture.createTwoOrganizations();
 * mvc.get().uri("/v1/admin/media/{id}", mediaOfB).with(fixture.as(orgs.adminA())).exchange(); // 404 (BR-1)
 * }</pre>
 */
@TestComponent
public class TenantFixture {

    private static final UUID FREE_PLAN_ID = UUID.fromString("f37ed337-e6db-47c1-bc30-b9c8943e6b55");

    private final JdbcClient jdbcClient;
    private final MembershipAuthoritiesConverter authoritiesConverter;

    TenantFixture(JdbcClient jdbcClient, MembershipAuthoritiesConverter authoritiesConverter) {
        this.jdbcClient = jdbcClient;
        this.authoritiesConverter = authoritiesConverter;
    }

    /** A user of a test organization. {@code organizationId} and {@code role} are null if unprovisioned. */
    public record TestUser(
            String subject,
            String email,
            @Nullable UUID organizationId,
            @Nullable Role role) {}

    /** Organization A with one user per role, and organization B with an admin. */
    public record TwoOrganizations(TestUser adminA, TestUser operatorA, TestUser viewerA, TestUser adminB) {

        public UUID organizationA() {
            return adminA.organizationId();
        }

        public UUID organizationB() {
            return adminB.organizationId();
        }
    }

    public TwoOrganizations createTwoOrganizations() {
        UUID organizationA = createOrganization("Organization A");
        UUID organizationB = createOrganization("Organization B");
        return new TwoOrganizations(
                addMember(organizationA, Role.ORG_ADMIN),
                addMember(organizationA, Role.OPERATOR),
                addMember(organizationA, Role.VIEWER),
                addMember(organizationB, Role.ORG_ADMIN));
    }

    /** A user who has logged in but never called {@code GET /v1/admin/me}: no organization, no role. */
    public TestUser newUnprovisionedUser() {
        String subject = UUID.randomUUID().toString();
        return new TestUser(subject, subject + "@example.com", null, null);
    }

    /** Authenticates a MockMvc request as the user, with a verified email. */
    public RequestPostProcessor as(TestUser user) {
        return jwt().jwt(token -> token.subject(user.subject())
                        .claim("email", user.email())
                        .claim("email_verified", true))
                .authorities(authoritiesConverter);
    }

    private UUID createOrganization(String name) {
        UUID id = UUID.randomUUID();
        jdbcClient
                .sql("INSERT INTO organization (id, name, created_at) VALUES (:id, :name, :now)")
                .param("id", id)
                .param("name", name)
                .param("now", OffsetDateTime.now(ZoneOffset.UTC))
                .update();
        jdbcClient
                .sql("""
                        INSERT INTO subscription (id, organization_id, plan_id, status)
                        VALUES (:id, :organizationId, :planId, 'ACTIVE')
                        """)
                .param("id", UUID.randomUUID())
                .param("organizationId", id)
                .param("planId", FREE_PLAN_ID)
                .update();
        return id;
    }

    private TestUser addMember(UUID organizationId, Role role) {
        String subject = UUID.randomUUID().toString();
        jdbcClient
                .sql("""
                        INSERT INTO membership (id, organization_id, external_user_id, role)
                        VALUES (:id, :organizationId, :subject, :role)
                        """)
                .param("id", UUID.randomUUID())
                .param("organizationId", organizationId)
                .param("subject", subject)
                .param("role", role.name())
                .update();
        return new TestUser(subject, subject + "@example.com", organizationId, role);
    }
}
