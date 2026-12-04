package io.github.tek0t0.signage.organization;

/**
 * Role of a user in their organization. Stored in {@code membership.role}; Keycloak knows nothing about
 * it. Higher roles include the lower ones (see {@code security.SecurityConfiguration#roleHierarchy}).
 */
public enum Role {
    /** Everything an editor can do, plus screens, pairing and organization settings. */
    ORG_ADMIN,
    /** Manages media, playlists and playlist assignment. */
    EDITOR,
    /** Read-only. */
    VIEWER
}
