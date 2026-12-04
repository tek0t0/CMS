package io.github.tek0t0.signage.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Requires {@code ORG_ADMIN}. Put it on every endpoint that changes screens, pairing (activation codes)
 * or organization settings. See the role matrix on {@link RequireEditor}.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("hasRole('ORG_ADMIN')")
public @interface RequireOrgAdmin {}
