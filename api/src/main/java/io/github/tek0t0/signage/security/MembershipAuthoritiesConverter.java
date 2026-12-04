package io.github.tek0t0.signage.security;

import io.github.tek0t0.signage.organization.OrganizationService;
import java.util.Collection;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Turns a verified token into authorities: {@code sub} → membership → {@code ROLE_<role>}. Roles live in
 * our database, not in Keycloak, so a role change takes effect on the next request without a new token.
 * A user without a membership (not provisioned yet) gets no authorities; they can only call
 * {@code GET /v1/admin/me}.
 */
class MembershipAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final OrganizationService organizationService;

    MembershipAuthoritiesConverter(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        return organizationService
                .findMembership(jwt.getSubject())
                .<Collection<GrantedAuthority>>map(
                        membership -> List.of(new SimpleGrantedAuthority("ROLE_" + membership.role())))
                .orElse(List.of());
    }
}
