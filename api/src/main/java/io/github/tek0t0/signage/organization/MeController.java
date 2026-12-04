package io.github.tek0t0.signage.organization;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /v1/admin/me}. Open to every authenticated user, whatever their role: a new user has no role
 * until this call provisions their organization (see {@code security.SecurityConfiguration}).
 */
@RestController
class MeController {

    private final OrganizationService organizationService;

    MeController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @GetMapping("/v1/admin/me")
    MeResponse me(@AuthenticationPrincipal Jwt jwt) {
        return organizationService.me(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")));
    }
}
