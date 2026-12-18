package io.github.mcchaos.distributedcalculator.frontend.session;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Checks the BFF session clocks on every request and refreshes the access
 * token server-side when the policy says so.
 *
 * <p>The login, callback and CSRF-token paths are skipped: the first two have
 * no session yet, and the CSRF endpoint must work before a session exists.</p>
 */
public class BffSessionFilter extends OncePerRequestFilter {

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
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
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
