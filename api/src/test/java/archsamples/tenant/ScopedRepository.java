package archsamples.tenant;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Sample for {@code ArchitectureTests}: a tenant repository with allowed and forbidden methods. */
interface ScopedRepository extends Repository<SampleEntity, UUID> {

    Optional<SampleEntity> findByIdAndOrganizationId(UUID id, UUID organizationId);

    SampleEntity save(SampleEntity entity);

    void delete(SampleEntity entity);

    // Violations: not scoped by organization.
    Optional<SampleEntity> findByName(String name);

    void delete(UUID id);
}
