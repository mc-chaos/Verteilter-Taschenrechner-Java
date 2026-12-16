package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * TASK-89 (Review F1-F3 of TASK-77): {@code isInvalidated} probes the session
 * outside the session lock. When the session is invalidated between that probe
 * and the {@code load} that uses it, {@code load} reports {@code null} and the
 * filter cannot tell "absent" from "invalidated": it lets the request continue
 * with the SecurityContext loaded from the dead session (or the CSRF filter
 * answers 500).
 */
class BffSessionFilterProbeRaceTest {

    @Test
    void sessionInvalidatedBetweenProbeAndLoadIsRejectedWithUnauthorizedAndNotServed()
            throws Exception {
        Instant now = Instant.now();
        BffSession bffSession = new BffSession("user-1", List.of("ROLE_USER"), "access-1",
                now, now.plusSeconds(3600), "refresh-1", "id-1", now, now);

        // The container still hands out the session object, but the first read
        // succeeds and the second fails: the invalidation lands exactly between
        // the isInvalidated probe and the load that uses the session.
        HttpSession httpSession = mock(HttpSession.class);
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenReturn(bffSession)
                .thenThrow(new IllegalStateException("Session already invalidated"));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/session");
        request.setSession(httpSession);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();
        FilterChain chain = (req, res) -> continued.set(true);

        BffSessionService service = new BffSessionService(
                new SessionPolicy(),
                token -> {
                    throw new AssertionError("must not refresh");
                },
                Clock.systemUTC());

        new BffSessionFilter(service).doFilter(request, response, chain);

        assertThat(response.getStatus())
                .as("an invalidated session must end the request with 401")
                .isEqualTo(401);
        assertThat(continued)
                .as("the request must not continue with the dead session")
                .isFalse();
    }
}
