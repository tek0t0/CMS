package io.github.tek0t0.signage.organization;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface OrganizationRepository extends Repository<Organization, UUID> {

    Optional<Organization> findById(UUID id);
}
