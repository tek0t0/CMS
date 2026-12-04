package io.github.tek0t0.signage.organization;

import io.github.tek0t0.signage.plan.PlanService;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Creates a new user's organization: the organization, the user as its {@link Role#ORG_ADMIN} and a
 * subscription to the default plan, in one transaction.
 *
 * <p>Idempotent under concurrency (two browser tabs on first login): the membership insert uses
 * {@code ON CONFLICT (external_user_id) DO NOTHING}. A second, parallel transaction blocks on the unique
 * index until the first commits, then inserts nothing; it rolls back, which removes its own organization,
 * and the caller reads the winner's membership. Uses JdbcClient because JPA cannot express
 * {@code ON CONFLICT}.
 */
@Component
class OrganizationProvisioner {

    private static final Logger log = LoggerFactory.getLogger(OrganizationProvisioner.class);

    private final JdbcClient jdbcClient;
    private final PlanService planService;
    private final TransactionTemplate transaction;
    private final Clock clock;

    OrganizationProvisioner(
            JdbcClient jdbcClient,
            PlanService planService,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.jdbcClient = jdbcClient;
        this.planService = planService;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactionManager);
        // Always its own transaction: if this request loses the race, only its own inserts are rolled back.
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * Provisions an organization for the user unless they already have a membership. Returns normally in
     * both cases; the caller reads the membership afterwards.
     */
    void provision(String externalUserId, String organizationName) {
        transaction.executeWithoutResult(status -> {
            UUID organizationId = UUID.randomUUID();
            jdbcClient
                    .sql("INSERT INTO organization (id, name, created_at) VALUES (:id, :name, :now)")
                    .param("id", organizationId)
                    .param("name", organizationName)
                    .param("now", OffsetDateTime.now(clock.withZone(ZoneOffset.UTC)))
                    .update();
            int memberships = jdbcClient
                    .sql("""
                            INSERT INTO membership (id, organization_id, external_user_id, role)
                            VALUES (:id, :organizationId, :externalUserId, :role)
                            ON CONFLICT (external_user_id) DO NOTHING
                            """)
                    .param("id", UUID.randomUUID())
                    .param("organizationId", organizationId)
                    .param("externalUserId", externalUserId)
                    .param("role", Role.ORG_ADMIN.name())
                    .update();
            if (memberships == 0) {
                // A parallel request provisioned this user first: discard our organization.
                status.setRollbackOnly();
                return;
            }
            planService.subscribeToDefaultPlan(organizationId);
            log.info("Provisioned organization {} for a new user", organizationId);
        });
    }
}
