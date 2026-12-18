package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

/**
 * The probe-to-use race of the BFF session filter.
 *
 * <p>{@link BffSessionService#load(HttpSession)} reports a session that the
 * container already invalidated as {@code null}, exactly like a session that
 * simply has no BFF record. The filter must tell the two apart: an invalidated
 * session ends the request (401, the chain is not called), an absent record
 * continues it. The probe read that makes that distinction must run under the
 * session lock, so a parallel login cannot store a record between the read and
 * its decision.</p>
 */
class BffSessionFilterProbeRaceTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");

    @Test
    void sessionInvalidatedBetweenTheFilterReadAndTheServiceReadIsRejectedWithoutBeingServed()
            throws Exception {
        BffSession bffSession = bffSession();

        // The first read succeeds, the second fails: the invalidation lands
        // between the filter's read and the read that uses the session. This
        // pins the load-ok-then-fail path (plain ABSENT today), not the
        // invalidated probe; the probe branch is pinned by
        // invalidatedSessionIsRejectedAndNotServed below.
        HttpSession httpSession = mock(HttpSession.class);
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenReturn(bffSession)
                .thenThrow(new IllegalStateException("Session already invalidated"));

        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        new BffSessionFilter(service()).doFilter(
                requestFor(httpSession), response, chain(continued));

        assertThat(response.getStatus())
                .as("an invalidated session must end the request with 401")
                .isEqualTo(401);
        assertThat(continued)
                .as("the request must not continue with the dead session")
                .isFalse();
    }

    @Test
    void invalidatedSessionIsRejectedAndNotServed() throws Exception {
        // A container-invalidated session: every read fails with
        // IllegalStateException (a MockHttpSession invalidated beforehand is
        // dropped by MockHttpServletRequest.getSession(false), so the contract
        // is modelled with a mock instead). The paired
        // absentSessionWithoutABffRecordContinues shows that a session without
        // a record is served; together they prove that the invalidation is
        // detected by the probe and not mistaken for absence.
        HttpSession httpSession = mock(HttpSession.class);
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenThrow(new IllegalStateException("Session already invalidated"));
        BffSessionService service = service();

        assertThat(service.load(httpSession))
                .as("an invalidated session looks absent to load: only the probe can tell them apart")
                .isNull();

        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        new BffSessionFilter(service).doFilter(
                requestFor(httpSession), response, chain(continued));

        assertThat(response.getStatus())
                .as("an invalidated session must end the request with 401")
                .isEqualTo(401);
        assertThat(continued)
                .as("the request must not be served from the invalidated session")
                .isFalse();
    }

    @Test
    void absentSessionWithoutABffRecordContinues() throws Exception {
        // A valid session that has no BFF record yet must not be rejected:
        // absent continues, only an invalidated session stops the request.
        MockHttpSession servletSession = new MockHttpSession();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        new BffSessionFilter(service()).doFilter(
                requestFor(servletSession), response, chain(continued));

        assertThat(servletSession.isInvalid()).isFalse();
        assertThat(continued)
                .as("a valid session without a BFF record must reach the chain")
                .isTrue();
        assertThat(response.getStatus())
                .as("an absent record must not be answered with 401")
                .isNotEqualTo(401);
    }

    @Test
    void aStoreCannotInterleaveWithTheProbeReadOfTheFilter() throws Exception {
        // The second read of the filter (the probe that tells invalidated from
        // absent) blocks while a parallel login stores a record. If the probe
        // runs without the session lock, the store slips in between the read
        // and the decision; with the lock the store has to wait.
        CountDownLatch firstReadDone = new CountDownLatch(1);
        CountDownLatch secondReadEntered = new CountDownLatch(1);
        CountDownLatch secondReadMayReturn = new CountDownLatch(1);
        CountDownLatch storeInterleaved = new CountDownLatch(1);
        AtomicBoolean secondReadBlocked = new AtomicBoolean();
        AtomicInteger reads = new AtomicInteger();

        HttpSession httpSession = mock(HttpSession.class);
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE)).thenAnswer(invocation -> {
            if (reads.incrementAndGet() == 1) {
                firstReadDone.countDown();
                return null;
            }
            secondReadBlocked.set(true);
            secondReadEntered.countDown();
            try {
                secondReadMayReturn.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
            secondReadBlocked.set(false);
            return null;
        });
        doAnswer(invocation -> {
            if (secondReadBlocked.get()) {
                storeInterleaved.countDown();
            }
            return null;
        }).when(httpSession).setAttribute(anyString(), any());

        BffSessionService service = service();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> filtered = pool.submit(() -> {
                new BffSessionFilter(service).doFilter(
                        requestFor(httpSession), new MockHttpServletResponse(),
                        (request, response) -> { });
                return null;
            });
            assertThat(firstReadDone.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(secondReadEntered.await(5, TimeUnit.SECONDS)).isTrue();

            Future<?> stored = pool.submit(() -> {
                service.store(httpSession, bffSession());
                return null;
            });

            boolean interleaved = storeInterleaved.await(2, TimeUnit.SECONDS);
            secondReadMayReturn.countDown();
            filtered.get(5, TimeUnit.SECONDS);
            stored.get(5, TimeUnit.SECONDS);

            assertThat(interleaved)
                    .as("a login must not store into the session while the probe read runs")
                    .isFalse();
        } finally {
            secondReadMayReturn.countDown();
            pool.shutdownNow();
        }
    }

    private static BffSessionService service() {
        return new BffSessionService(
                new SessionPolicy(),
                token -> {
                    throw new AssertionError("must not refresh");
                },
                Clock.systemUTC());
    }

    private static BffSession bffSession() {
        return new BffSession("user-1", List.of("ROLE_USER"), "access-1",
                START, START.plusSeconds(3600), "refresh-1", "id-1", START, START);
    }

    private static MockHttpServletRequest requestFor(HttpSession httpSession) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/session");
        request.setSession(httpSession);
        return request;
    }

    private static FilterChain chain(AtomicBoolean continued) {
        return (request, response) -> continued.set(true);
    }
}
