package io.github.mcchaos.distributedcalculator.frontend.session;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks the BFF session clocks on every request and refreshes the access
 * token server-side when the policy says so.
 *
 * <p>The login, callback and CSRF-token paths are skipped: the first two have
 * no session yet, and the CSRF endpoint must work before a session exists.</p>
 */
public class BffSessionFilter extends OncePerRequestFilter {

    /**
     * Entry point of the OIDC authorization code flow. A browser request whose
     * BFF session ended is sent here with the originally requested URL as
     * return URL instead of a bare 401.
     */
    static final String LOGIN_ENTRY_POINT = "/oauth2/authorization/rauthy";

    private static final String RETURN_URL_PARAMETER = "returnUrl";

    private final BffSessionService sessions;

    public BffSessionFilter(BffSessionService sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        HttpSession httpSession = request.getSession(false);
        if (httpSession != null) {
            if (sessions.load(httpSession) == null) {
                if (sessions.isInvalidated(httpSession)) {
                    // The container still handed out the session object
                    // although it was invalidated (concurrent logout, expiry)
                    // between the lookup and the read: the request must not
                    // continue with a SecurityContext from a dead session.
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
            } else {
                BffSessionService.State state = sessions.ensureFresh(httpSession);
                // Exhaustive over every state on purpose: a switch expression
                // without a default branch makes a future enum constant a
                // compile error instead of letting it slip through fail-open.
                boolean usable = switch (state) {
                    case ACTIVE, REFRESHED -> true;
                    case DESTROYED, ABSENT, REPLACED -> false;
                };
                if (!usable) {
                    // The session was invalidated (expired, refused refresh),
                    // vanished during the refresh (the IdP call re-read it
                    // under the session lock and found it gone), or was
                    // replaced by another login: the request must not continue
                    // with the SecurityContext loaded from the now dead or
                    // replaced session. REPLACED must not invalidate the
                    // HttpSession because the new login's session must survive.
                    reject(request, response);
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }

    /**
     * Ends an unservable request. The REST API keeps the JSON-friendly 401
     * (the WebUI signs out on it); a browser request is redirected to the
     * login entry point, carrying the requested URL as return URL so the
     * sign-in leads back to the page the user asked for.
     */
    private static void reject(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        if (request.getRequestURI().startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        String returnUrl = request.getRequestURI();
        if (request.getQueryString() != null && !request.getQueryString().isEmpty()) {
            returnUrl += "?" + request.getQueryString();
        }
        response.sendRedirect(LOGIN_ENTRY_POINT + "?" + RETURN_URL_PARAMETER + "="
                + URLEncoder.encode(returnUrl, StandardCharsets.UTF_8));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/login/")
                || path.startsWith("/oauth2/")
                || path.equals("/logout")
                || path.equals("/api/csrf");
    }
}
