package archsamples.tenant;

import java.util.UUID;
import org.springframework.data.repository.CrudRepository;

/** Sample for {@code ArchitectureTests}: violation, inherits findById(id) and findAll() without tenant. */
interface UnscopedCrudRepository extends CrudRepository<SampleEntity, UUID> {}
