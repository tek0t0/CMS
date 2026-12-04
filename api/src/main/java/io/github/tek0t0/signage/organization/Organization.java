package io.github.tek0t0.signage.organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** An organization (tenant). Created by {@link OrganizationProvisioner}; read here. */
@Entity
@Table(name = "organization")
class Organization {

    @Id
    private UUID id;

    private String name;

    @Column(name = "time_zone")
    private String timeZone;

    protected Organization() {}

    UUID id() {
        return id;
    }

    String name() {
        return name;
    }

    String timeZone() {
        return timeZone;
    }
}
