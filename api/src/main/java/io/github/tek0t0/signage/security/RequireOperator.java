package io.github.tek0t0.signage.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Requires {@code OPERATOR} or higher. Put it on every endpoint that changes media, playlists, playlist
 * assignment, screens or pairing: the day-to-day work of running the screens.
 *
 * <p>Role matrix (overview, section F):
 *
 * <table>
 *   <tr><th>Action</th><th>VIEWER</th><th>OPERATOR</th><th>ORG_ADMIN</th></tr>
 *   <tr><td>Read anything in the organization (default for {@code /v1/admin/**})</td><td>yes</td><td>yes</td><td>yes</td></tr>
 *   <tr><td>Media, playlists, playlist assignment, screens, pairing ({@link RequireOperator})</td><td>no</td><td>yes</td><td>yes</td></tr>
 *   <tr><td>Organization settings (name, time zone), plan; later users and billing ({@link RequireOrgAdmin})</td><td>no</td><td>no</td><td>yes</td></tr>
 * </table>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("hasRole('OPERATOR')")
public @interface RequireOperator {}
