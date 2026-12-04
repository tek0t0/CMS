package io.github.tek0t0.signage.plan;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface PlanRepository extends Repository<Plan, UUID> {

    Optional<Plan> findById(UUID id);
}
