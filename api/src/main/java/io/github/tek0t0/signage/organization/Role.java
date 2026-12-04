package io.github.tek0t0.signage.organization;

/**
 * Role of a user in their organization. Stored in {@code membership.role}; Keycloak knows nothing about
 * it. Higher roles include the lower ones (see {@code security.SecurityConfiguration#roleHierarchy}).
 */
public enum Role {
    /** Everything an operator can do, plus account administration: organization settings, plan, users. */
    ORG_ADMIN,
    /** Runs the screens day to day: media, playlists, playlist assignment, screens and pairing. */
    OPERATOR,
    /** Read-only. Dormant in the MVP: nobody gets it until invitations exist. */
    VIEWER
}
