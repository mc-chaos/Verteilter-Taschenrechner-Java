package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.ref.WeakReference;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

/**
 * The ended-session bookkeeping of {@link BffSessionService}.
 *
 * <p>{@code ENDED_SESSIONS} remembers a session that this service ended so the
 * next request reports it as absent instead of destroyed. The bookkeeping must
 * not keep the token-bearing {@link jakarta.servlet.http.HttpSession} objects
 * alive, must stay bounded, and must agree with itself: a session this service
 * ended is absent, a session the container ended is destroyed.</p>
 */
class BffSessionEndedTrackingTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");
    /** Reaches the sliding idle bound, so the next access destroys the session. */
    private static final Instant IDLE_BOUND = START.plusSeconds(3600);

    @Test
    void destroyedSessionIsNotStronglyRetainedByTheEndedSessionTracking() {
        WeakReference<MockHttpSession> ended = destroyOneSessionAndForget();

        awaitCollected(ended);
    }

    @Test
    void requestAfterEndSessionIsReportedAbsentNotDestroyed() {
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session());
        BffSessionService service = service(START);

        assertThat(service.endSession(servletSession)).isEqualTo("id-1");
        assertThat(servletSession.isInvalid()).isTrue();

        assertThat(service.ensureFresh(servletSession))
                .as("a session ended by this service's logout is absent, not destroyed")
                .isEqualTo(BffSessionService.State.ABSENT);
    }

    @Test
    void sessionEndedByTheContainerIsReportedDestroyedNotAbsent() {
        // invalidate() fails because the container ended the session first.
        // This service did not end it, so it must not be remembered as ended
        // by the service: the next request has to report DESTROYED.
        MockHttpSession servletSession = new MockHttpSession() {
            @Override
            public void invalidate() {
                super.invalidate();
                throw new IllegalStateException("The session has already been invalidated");
            }
        };
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session());
        BffSessionService service = service(IDLE_BOUND);

        assertThat(service.ensureFresh(servletSession))
                .isEqualTo(BffSessionService.State.DESTROYED);
        assertThat(service.ensureFresh(servletSession))
                .as("a session ended by the container must not be remembered as service-ended")
                .isEqualTo(BffSessionService.State.DESTROYED);
    }

    /**
     * Destroys one session at the idle bound and returns only a weak reference
     * to it, so the calling frame holds no strong reference of its own.
     */
    private static WeakReference<MockHttpSession> destroyOneSessionAndForget() {
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session());
        BffSessionService service = service(IDLE_BOUND);
        assertThat(service.ensureFresh(servletSession))
                .isEqualTo(BffSessionService.State.DESTROYED);
        assertThat(servletSession.isInvalid()).isTrue();
        return new WeakReference<>(servletSession);
    }

    /**
     * Forces collection with memory pressure. A strong reference anywhere in
     * the service keeps the referent alive and fails the assertion.
     */
    private static void awaitCollected(WeakReference<?> reference) {
        List<byte[]> pressure = new ArrayList<>();
        try {
            for (int attempt = 0; attempt < 50 && reference.get() != null; attempt++) {
                pressure.add(new byte[1 << 20]);
                System.gc();
                try {
                    Thread.sleep(10);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
                if (pressure.size() > 8) {
                    pressure.clear();
                }
            }
        } finally {
            pressure.clear();
        }
        assertThat(reference.get())
                .as("the ended-session tracking must not keep the token-bearing session alive")
                .isNull();
    }

    private static BffSessionService service(Instant now) {
        return new BffSessionService(
                new SessionPolicy(),
                token -> {
                    throw new AssertionError("must not refresh");
                },
                Clock.fixed(now, ZoneOffset.UTC));
    }

    private static BffSession session() {
        return new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                START, START.plusSeconds(3600), "refresh-1", "id-1", START, START);
    }
}
