package io.github.tek0t0.signage.security;

import io.github.tek0t0.signage.organization.MembershipSummary;
import io.github.tek0t0.signage.organization.OrganizationService;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * The tenant of the current request, resolved from the verified token: {@code sub} → membership →
 * organization. Services use it to scope every query; the organization never comes from request input
 * (BR-1, REQ-007).
 *
 * <p>Fails with {@link AccessDeniedException} (403) when there is no authenticated admin user or the user
 * has no organization yet. Admin endpoints are already closed to such users, so this is a second fence.
 */
@Component
public class CurrentTenant {

    private final OrganizationService organizationService;

    CurrentTenant(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    /** Organization of the caller; pass it to every tenant repository method. */
    public UUID organizationId() {
        return membership().organizationId();
    }

    /** {@code sub} of the caller, e.g. for {@code created_by} columns. */
    public String userId() {
        return authentication().getName();
    }

    private MembershipSummary membership() {
        return organizationService
                .findMembership(authentication().getName())
                .orElseThrow(() -> new AccessDeniedException("The user has no organization"));
    }

    private static JwtAuthenticationToken authentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication;
        }
        throw new AccessDeniedException("No authenticated admin user");
    }
}
