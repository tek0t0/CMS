package io.github.tek0t0.signage.security;

import io.github.tek0t0.signage.organization.OrganizationService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Admin API security: a stateless OAuth2 resource server (ADR-003). Keycloak proves who the caller is;
 * the organization and the role come from our {@code membership} table (ADR-002).
 *
 * <p>URL rules are the outer fence, {@code @RequireOperator} / {@code @RequireOrgAdmin} on each write
 * endpoint the inner one:
 *
 * <ul>
 *   <li>{@code /actuator/health/**}: public (probes, uptime check).
 *   <li>{@code GET /v1/admin/me}: any authenticated user; this call provisions a new user's organization.
 *   <li>{@code /v1/admin/**}: at least {@code VIEWER}, so an endpoint that forgets its annotation is still
 *       closed to users without an organization.
 *   <li>Everything else, including {@code /v1/player/**} until device tokens exist: denied.
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            ProblemDetailsSecurityHandler problemDetailsHandler)
            throws Exception {
        return http
                // Bearer tokens only, no cookies: no session to keep and no CSRF to defend against.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(requests -> requests
                        // Error dispatches carry the original response; never block them.
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**")
                        .permitAll()
                        .requestMatchers("/v1/admin/me")
                        .authenticated()
                        .requestMatchers("/v1/admin/**")
                        .hasRole("VIEWER")
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(problemDetailsHandler)
                        .accessDeniedHandler(problemDetailsHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problemDetailsHandler)
                        .accessDeniedHandler(problemDetailsHandler))
                .build();
    }

    /**
     * Declared here, not as a {@code @Component}: {@code @WebMvcTest} slices pick up every {@code Converter}
     * component, and this one needs the database.
     */
    @Bean
    MembershipAuthoritiesConverter membershipAuthoritiesConverter(OrganizationService organizationService) {
        return new MembershipAuthoritiesConverter(organizationService);
    }

    /** Authorities from our membership table instead of Keycloak's scopes or roles. */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter(MembershipAuthoritiesConverter authoritiesConverter) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    /**
     * {@code ORG_ADMIN > OPERATOR > VIEWER}: a check for a role also admits every higher role. Used by the URL
     * rules and by method security. Static, as Spring Security recommends for beans that method security
     * needs early.
     */
    @Bean
    static RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.withDefaultRolePrefix()
                .role("ORG_ADMIN")
                .implies("OPERATOR")
                .role("OPERATOR")
                .implies("VIEWER")
                .build();
    }
}
