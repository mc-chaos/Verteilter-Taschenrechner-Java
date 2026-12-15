package io.github.mcchaos.distributedcalculator.frontend.session;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Session endpoints of the BFF: CSRF token delivery, session status and the
 * server half of the RP-initiated logout.
 */
@RestController
public class SessionController {

    private final BffSessionService sessions;
    private final String endSessionUri;
    private final String postLogoutRedirectUri;

    public SessionController(BffSessionService sessions,
                             @Value("${calculator.idp.end-session-uri}") String endSessionUri,
                             @Value("${calculator.idp.post-logout-redirect-uri}") String postLogoutRedirectUri) {
        this.sessions = sessions;
        this.endSessionUri = endSessionUri;
        this.postLogoutRedirectUri = postLogoutRedirectUri;
    }

    public record CsrfResponse(String headerName, String parameterName, String token) {
    }

    public record SessionResponse(String subject, List<String> roles) {
    }

    /** Hands the synchronizer token to the same-origin WebUI. */
    @GetMapping("/api/csrf")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(
                csrfToken.getHeaderName(), csrfToken.getParameterName(), csrfToken.getToken());
    }

    /** Tells the WebUI whether the session is still usable. */
    @GetMapping("/api/session")
    public ResponseEntity<SessionResponse> session(HttpServletRequest request) {
        BffSession session = sessions.load(request.getSession(false));
        if (session == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(new SessionResponse(session.subject(), session.roles()));
    }

    /**
     * Ends the application session and redirects to the IdP end-session
     * endpoint with {@code id_token_hint} and the fixed post-logout redirect.
     *
     * <p>CSRF protection applies: this is a state-changing POST.</p>
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession httpSession = request.getSession(false);
        String idToken =
                sessions.endSession(httpSession);

        UriComponentsBuilder redirect = UriComponentsBuilder.fromUriString(endSessionUri)
                .queryParam("post_logout_redirect_uri", postLogoutRedirectUri);
        if (idToken != null) {
            redirect.queryParam("id_token_hint", idToken);
        }
        URI location = URI.create(redirect.encode().build().toUriString());
        return ResponseEntity.status(HttpStatus.FOUND).location(location).build();
    }
}
