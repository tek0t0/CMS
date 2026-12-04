package io.github.tek0t0.signage.plan;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** A plan row (seeded by migrations, never written by the application). Limits are mapped when needed. */
@Entity
@Table(name = "plan")
class Plan {

    @Id
    private UUID id;

    private String code;

    protected Plan() {}

    UUID id() {
        return id;
    }

    String code() {
        return code;
    }
}
