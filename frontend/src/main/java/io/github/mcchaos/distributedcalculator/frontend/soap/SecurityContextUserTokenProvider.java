package io.github.mcchaos.distributedcalculator.frontend.soap;

import io.github.mcchaos.distributedcalculator.frontend.session.BffSession;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Reads the user access token from the authenticated request principal.
 *
 * <p>Two sources exist: the bearer path of the frontend REST API (a {@link Jwt}
 * in the security context) and the browser path (the access token held in the
 * server-side BFF session). The refresh token is never returned.</p>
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
        String sessionToken =
                bffSessionAccessToken();
        if (sessionToken != null && !sessionToken.isBlank()) {
            return sessionToken;
        }
        throw new TokenExchangeException("No user access token in the security context");
    }

    private String bffSessionAccessToken() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpSession httpSession = servletAttributes.getRequest().getSession(false);
            if (httpSession != null) {
                try {
                    Object value = httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE);
                    if (value instanceof BffSession session) {
                        return session.accessToken();
                    }
                } catch (IllegalStateException invalidated) {
                    // An invalidated session is absent, not an error (see
                    // BffSessionService.load).
                    return null;
                }
            }
        }
        return null;
    }
}
