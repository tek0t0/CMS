package io.github.tek0t0.signage.plan;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the plan module: subscriptions and (later) entitlements. */
@Service
@EnableConfigurationProperties(PlanProperties.class)
public class PlanService {

    private final JdbcClient jdbcClient;
    private final SubscriptionRepository subscriptions;
    private final PlanRepository plans;
    private final PlanProperties properties;
    private final Clock clock;

    PlanService(
            JdbcClient jdbcClient,
            SubscriptionRepository subscriptions,
            PlanRepository plans,
            PlanProperties properties,
            Clock clock) {
        this.jdbcClient = jdbcClient;
        this.subscriptions = subscriptions;
        this.plans = plans;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Subscribes a new organization to the default plan. Must run inside the caller's provisioning
     * transaction, so the organization and its subscription are created together or not at all.
     *
     * @throws IllegalStateException if the configured default plan does not exist (a configuration error)
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void subscribeToDefaultPlan(UUID organizationId) {
        int inserted = jdbcClient
                .sql("""
                        INSERT INTO subscription (id, organization_id, plan_id, status, period_start)
                        SELECT :id, :organizationId, p.id, 'ACTIVE', :now
                        FROM plan p
                        WHERE p.code = :planCode
                        """)
                .param("id", UUID.randomUUID())
                .param("organizationId", organizationId)
                .param("now", OffsetDateTime.now(clock.withZone(ZoneOffset.UTC)))
                .param("planCode", properties.defaultPlanCode())
                .update();
        if (inserted != 1) {
            throw new IllegalStateException("Default plan '" + properties.defaultPlanCode() + "' does not exist");
        }
    }

    /** The plan of the given organization. Every provisioned organization has a subscription. */
    @Transactional(readOnly = true)
    public PlanSummary currentPlan(UUID organizationId) {
        Subscription subscription = subscriptions
                .findByOrganizationId(organizationId)
                .orElseThrow(
                        () -> new IllegalStateException("Organization " + organizationId + " has no subscription"));
        Plan plan = plans.findById(subscription.planId()).orElseThrow();
        return new PlanSummary(plan.code());
    }
}
