package io.github.mcchaos.distributedcalculator.frontend.session;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

/**
 * Creates the server-side BFF session after a successful PKCE login.
 *
 * <p>Only the opaque session cookie leaves the server. The access, refresh and
 * id tokens are stored in the {@link HttpSession} record.</p>
 */
public class BffLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final BffSessionService sessions;
    private final OAuth2AuthorizedClientRepository authorizedClients;
    private final String registrationId;

    public BffLoginSuccessHandler(BffSessionService sessions,
                                  OAuth2AuthorizedClientRepository authorizedClients,
                                  String registrationId) {
        this.sessions = sessions;
        this.authorizedClients = authorizedClients;
        this.registrationId = registrationId;
        setDefaultTargetUrl("/");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication)
            throws ServletException, IOException {
        OAuth2AuthorizedClient client = authorizedClients.loadAuthorizedClient(
                registrationId, authentication, request);
        if (client == null || client.getAccessToken() == null) {
            throw new IllegalStateException("No authorized client for the BFF session");
        }

        Instant now = Instant.now();
        Instant accessIssuedAt = client.getAccessToken().getIssuedAt() != null
                ? client.getAccessToken().getIssuedAt()
                : now;
        Instant accessExpiresAt = client.getAccessToken().getExpiresAt() != null
                ? client.getAccessToken().getExpiresAt()
                : accessIssuedAt.plus(SessionPolicy.ACCESS_TOKEN_LIFETIME);
        String refreshToken =
                client.getRefreshToken() == null
                ? null
                : client.getRefreshToken().getTokenValue();

        String idToken = null;
        Instant idpSessionStartedAt = now;
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            OidcIdToken oidcIdToken =
                    oidcUser.getIdToken();
            idToken =
                    oidcIdToken.getTokenValue();
            if (oidcIdToken.getIssuedAt() != null) {
                idpSessionStartedAt = oidcIdToken.getIssuedAt();
            }
        }

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        String subject = authentication.getName();
        if (authentication instanceof OAuth2AuthenticationToken oauth
                && oauth.getPrincipal() instanceof OidcUser oidcUser
                && oidcUser.getSubject() != null) {
            subject = oidcUser.getSubject();
        }

        BffSession bffSession = new BffSession(
                subject,
                roles,
                client.getAccessToken().getTokenValue(),
                accessIssuedAt,
                accessExpiresAt,
                refreshToken,
                idToken,
                idpSessionStartedAt,
                now);
        HttpSession httpSession = request.getSession(true);
        sessions.store(httpSession, bffSession);

        super.onAuthenticationSuccess(request, response, authentication);
    }
}
