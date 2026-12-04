package io.github.tek0t0.signage.organization;

import io.github.tek0t0.signage.plan.PlanService;
import io.github.tek0t0.signage.plan.PlanSummary;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public API of the organization module: memberships (tenant resolution) and first-login provisioning. */
@Service
public class OrganizationService {

    private static final int MAX_DERIVED_NAME_LENGTH = 100;

    private final MembershipRepository memberships;
    private final OrganizationRepository organizations;
    private final OrganizationProvisioner provisioner;
    private final PlanService planService;

    OrganizationService(
            MembershipRepository memberships,
            OrganizationRepository organizations,
            OrganizationProvisioner provisioner,
            PlanService planService) {
        this.memberships = memberships;
        this.organizations = organizations;
        this.provisioner = provisioner;
        this.planService = planService;
    }

    /**
     * The organization and role of a user, identified by the {@code sub} claim of their verified token.
     * Empty for a user who has not been provisioned yet (never called {@code GET /v1/admin/me}).
     */
    @Transactional(readOnly = true)
    public Optional<MembershipSummary> findMembership(String externalUserId) {
        return memberships.findByExternalUserId(externalUserId).map(Membership::toSummary);
    }

    /**
     * Who the caller is. Provisions their organization on the first call. Deliberately not transactional:
     * provisioning commits in its own transaction before the membership is read again, so a request that
     * lost a provisioning race sees the winner's rows.
     *
     * @param externalUserId {@code sub} claim of the verified token
     * @param email {@code email} claim, may be missing
     * @param emailVerified {@code email_verified} claim; a new user needs a verified email
     */
    MeResponse me(String externalUserId, @Nullable String email, boolean emailVerified) {
        MembershipSummary membership =
                findMembership(externalUserId).orElseGet(() -> provisionAndRead(externalUserId, email, emailVerified));
        Organization organization = organizations
                .findById(membership.organizationId())
                .orElseThrow(() -> new IllegalStateException("Membership without organization"));
        PlanSummary plan = planService.currentPlan(organization.id());
        return new MeResponse(
                new MeResponse.UserResponse(externalUserId, email),
                new MeResponse.OrganizationResponse(organization.id(), organization.name(), organization.timeZone()),
                membership.role(),
                new MeResponse.PlanResponse(plan.code()));
    }

    private MembershipSummary provisionAndRead(String externalUserId, @Nullable String email, boolean emailVerified) {
        if (!emailVerified) {
            throw new EmailNotVerifiedException();
        }
        provisioner.provision(externalUserId, organizationNameFor(email));
        return findMembership(externalUserId)
                .orElseThrow(() -> new IllegalStateException("Membership missing right after provisioning"));
    }

    /** "anna's organization" for anna@example.com; the name becomes editable in the settings later. */
    static String organizationNameFor(@Nullable String email) {
        if (email == null || email.indexOf('@') < 1) {
            return "My organization";
        }
        String localPart = email.substring(0, email.indexOf('@'));
        String name = localPart + "'s organization";
        return name.length() <= MAX_DERIVED_NAME_LENGTH ? name : name.substring(0, MAX_DERIVED_NAME_LENGTH);
    }
}
