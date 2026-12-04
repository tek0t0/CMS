package io.github.tek0t0.signage.plan;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * The plan an organization is on. Read through JPA; created with JdbcClient as part of the provisioning
 * transaction (see {@link PlanService#subscribeToDefaultPlan}). Status and billing period are mapped once
 * billing needs them.
 */
@Entity
@Table(name = "subscription")
class Subscription {

    @Id
    private UUID id;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "plan_id")
    private UUID planId;

    protected Subscription() {}

    UUID planId() {
        return planId;
    }
}
