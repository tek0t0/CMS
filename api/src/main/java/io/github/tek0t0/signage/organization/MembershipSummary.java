package io.github.tek0t0.signage.organization;

import java.util.UUID;

/** Which organization a user belongs to, and with which role. */
public record MembershipSummary(UUID organizationId, Role role) {}
