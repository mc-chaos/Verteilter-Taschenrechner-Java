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
        if (httpSession != null && sessions.load(httpSession) != null) {
            sessions.ensureFresh(httpSession);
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
