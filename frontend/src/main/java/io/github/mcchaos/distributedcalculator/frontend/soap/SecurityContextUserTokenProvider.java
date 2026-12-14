package io.github.mcchaos.distributedcalculator.frontend.soap;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Reads the user access token from the authenticated request principal.
 *
 * <p>This covers the bearer path of the frontend REST API. The browser session
 * path is supplied by the BFF session (TASK-34.7.6.1); it replaces this
 * provider's source without changing the SOAP interceptor.</p>
 */
@Component
public class SecurityContextUserTokenProvider implements UserTokenProvider {

    @Override
    public String currentUserToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication.getToken().getTokenValue();
        }
        if (authentication != null && authentication.getCredentials() instanceof Jwt jwt) {
            return jwt.getTokenValue();
        }
        throw new TokenExchangeException("No user access token in the security context");
    }
}
