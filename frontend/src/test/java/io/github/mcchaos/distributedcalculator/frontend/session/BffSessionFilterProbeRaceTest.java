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
import java.util.concurrent.FutureTask;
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
        // pins the load-ok-then-fail path: the second read is the probe,
        // load() reports the dead session as null, the probe (under the
        // session lock) sees the invalidation and ensureFresh answers
        // DESTROYED, so the request is rejected. The probe branch is also
        // pinned by invalidatedSessionIsRejectedAndNotServed below.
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
        //
        // The store start is coupled to the blocking probe by a latch, and the
        // verdict does not rest on a time window: the store thread must be seen
        // waiting at the session monitor before the probe is released. Only
        // then does "the store did not run" say something about the lock and
        // not about a slow scheduler.
        CountDownLatch firstReadDone = new CountDownLatch(1);
        CountDownLatch secondReadEntered = new CountDownLatch(1);
        CountDownLatch secondReadMayReturn = new CountDownLatch(1);
        CountDownLatch storeStarted = new CountDownLatch(1);
        CountDownLatch storeDone = new CountDownLatch(1);
        CountDownLatch storeInterleaved = new CountDownLatch(1);
        CountDownLatch storeRan = new CountDownLatch(1);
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
                // Long enough that a correct store thread blocks at the
                // monitor while a buggy one stores at once; the verdict itself
                // does not depend on this bound.
                secondReadMayReturn.await(30, TimeUnit.SECONDS);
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
            storeRan.countDown();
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

            FutureTask<Void> stored = new FutureTask<>(() -> {
                storeStarted.countDown();
                try {
                    service.store(httpSession, bffSession());
                } finally {
                    storeDone.countDown();
                }
                return null;
            });
            Thread storeThread = new Thread(stored, "session-store");
            storeThread.setDaemon(true);
            storeThread.start();
            assertThat(storeStarted.await(5, TimeUnit.SECONDS)).isTrue();

            // The store thread either waits at the session monitor (the probe
            // holds the lock) or it finishes. The wait only bounds a
            // pathological scheduler; the assertion is on the observed state.
            awaitBlockedOrDone(storeThread, storeDone);

            assertThat(storeDone.getCount())
                    .as("a login must not finish storing while the probe read runs")
                    .isEqualTo(1);
            assertThat(storeInterleaved.getCount())
                    .as("a login must not store into the session while the probe read runs")
                    .isEqualTo(1);

            secondReadMayReturn.countDown();
            filtered.get(5, TimeUnit.SECONDS);
            stored.get(5, TimeUnit.SECONDS);

            // Non-vacuous: after the probe returned the store really runs, so
            // the checks above were about a store that could have interleaved.
            assertThat(storeRan.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(storeInterleaved.getCount())
                    .as("the store must not have run while the probe read was blocked")
                    .isEqualTo(1);
        } finally {
            secondReadMayReturn.countDown();
            pool.shutdownNow();
        }
    }

    /**
     * Waits until the store thread is blocked at the session monitor or has
     * finished. The deadline is a safety net for a pathological scheduler, not
     * the criterion: a buggy store finishes, a correct one blocks.
     */
    private static void awaitBlockedOrDone(Thread storeThread, CountDownLatch storeDone)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (storeThread.getState() != Thread.State.BLOCKED
                && storeDone.getCount() != 0
                && System.nanoTime() < deadline) {
            Thread.sleep(5);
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
