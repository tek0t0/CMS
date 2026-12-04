package io.github.tek0t0.signage.organization;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Response of {@code GET /v1/admin/me} (contract: {@code MeResponse}). */
record MeResponse(UserResponse user, OrganizationResponse organization, Role role, PlanResponse plan) {

    record UserResponse(String id, @Nullable String email) {}

    record OrganizationResponse(UUID id, String name, String timeZone) {}

    record PlanResponse(String code) {}
}
