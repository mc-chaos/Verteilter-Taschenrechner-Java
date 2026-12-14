package io.github.mcchaos.distributedcalculator.frontend.api;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Reads the validated principal {@code sub} of the current request.
 *
 * <p>Two sources exist, mirroring the token carriers: a bearer
 * {@link JwtAuthenticationToken} on the frontend REST API and the OIDC login
 * of the browser BFF session. Both were validated before the request reaches
 * the controller; the value is never taken from the request body.</p>
 */
@Component
public class CallerSubject {

    /** The {@code sub} of the authenticated caller. */
    public String currentSubject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated caller");
        }
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication.getToken().getSubject();
        }
        if (authentication.getPrincipal() instanceof OidcUser oidcUser
                && oidcUser.getSubject() != null) {
            return oidcUser.getSubject();
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return authentication.getName();
    }

    /**
     * Whether the validated caller carries the {@code admin} role.
     *
     * <p>The flag is authority {@code ROLE_ADMIN} of the already validated
     * authentication (the {@code roles} claim mapped by
     * {@code RolesClaimConverter}), never a request parameter, header or body
     * field.</p>
     */
    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
