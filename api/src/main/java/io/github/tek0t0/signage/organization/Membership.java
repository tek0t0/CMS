package io.github.tek0t0.signage.organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * Links an identity-provider user ({@code sub} claim) to one organization with one role. One
 * organization per user in the MVP ({@code external_user_id} is unique).
 */
@Entity
@Table(name = "membership")
class Membership {

    @Id
    private UUID id;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "external_user_id")
    private String externalUserId;

    @Enumerated(EnumType.STRING)
    private Role role;

    protected Membership() {}

    MembershipSummary toSummary() {
        return new MembershipSummary(organizationId, role);
    }
}
