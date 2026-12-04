package io.github.tek0t0.signage.plan;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface SubscriptionRepository extends Repository<Subscription, UUID> {

    Optional<Subscription> findByOrganizationId(UUID organizationId);
}
