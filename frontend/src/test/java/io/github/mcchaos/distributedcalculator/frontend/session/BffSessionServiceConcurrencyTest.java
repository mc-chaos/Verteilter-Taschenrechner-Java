package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Two requests of the same browser session hitting {@link BffSessionService#ensureFresh}
 * at the same time must neither fail the request nor act twice.
 */
class BffSessionServiceConcurrencyTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");
    /** How long the fake IdP call hangs at most, so a broken test cannot hang forever. */
    private static final long IDP_HOLD_SECONDS = 30;
    /** A second access must answer well before the hanging IdP call returns. */
    private static final long SECOND_ACCESS_BOUND_MILLIS = 2000;

    private final SessionPolicy policy = new SessionPolicy();
    private final HttpSession httpSession = mock(HttpSession.class);

    private static BffSession session() {
        return new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                START, START.plusSeconds(3600), "refresh-1", "id-1", START, START);
    }

    @Test
    void concurrentRequestsAtTheBoundInvalidateOnceAndDoNotFail() throws Exception {
        // A real session object: a read after the invalidation and a second
        // invalidation fail exactly as they do in a container.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session());

        // The idle bound is reached: the first request must end the session,
        // the second one must not fail on it.
        Instant now = START.plusSeconds(3600);
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    throw new AssertionError("must not refresh at the bound");
                },
                Clock.fixed(now, ZoneOffset.UTC));

        List<BffSessionService.State> states = awaitBoth(runBoth(service, servletSession));

        assertThat(states).containsExactlyInAnyOrder(
                BffSessionService.State.DESTROYED, BffSessionService.State.ABSENT);
        assertThat(servletSession.isInvalid()).isTrue();
    }

    @Test
    void aSessionEndedByAnotherRequestIsReportedAsDestroyed() {
        // A concurrent logout or the container can end the session between
        // the load and the invalidation. That second invalidation must be
        // tolerated: the session is gone, which is what the request wanted.
        MockHttpSession servletSession = new MockHttpSession() {
            @Override
            public void invalidate() {
                throw new IllegalStateException("The session has already been invalidated");
            }
        };
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session());

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    throw new AssertionError("must not refresh at the bound");
                },
                Clock.fixed(START.plusSeconds(3600), ZoneOffset.UTC));

        assertThat(service.ensureFresh(servletSession))
                .isEqualTo(BffSessionService.State.DESTROYED);
    }

    @Test
    void concurrentRequestsAtTheRefreshThresholdRefreshOnceAndDoNotFail() throws Exception {
        BffSession[] stored = {session()};
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);

        AtomicInteger refreshes = new AtomicInteger();
        CountDownLatch idpCallStarted = new CountDownLatch(1);
        CountDownLatch idpCallMayFinish = new CountDownLatch(1);
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    int call = refreshes.incrementAndGet();
                    idpCallStarted.countDown();
                    try {
                        idpCallMayFinish.await(IDP_HOLD_SECONDS, TimeUnit.SECONDS);
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    }
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-" + call, null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        ExecutorService pool = daemonPool();
        try {
            Future<BffSessionService.State> refreshing =
                    pool.submit(() -> service.ensureFresh(httpSession));
            assertThat(idpCallStarted.await(5, TimeUnit.SECONDS))
                    .as("the first request must reach the IdP refresh")
                    .isTrue();

            // The second request arrives while the IdP call is still running.
            // It must be served at once with the current tokens: neither a
            // second refresh nor a wait for the first one.
            Future<BffSessionService.State> second =
                    pool.submit(() -> service.ensureFresh(httpSession));
            assertThat(second.get(SECOND_ACCESS_BOUND_MILLIS, TimeUnit.MILLISECONDS))
                    .isEqualTo(BffSessionService.State.ACTIVE);
            assertThat(refreshes)
                    .as("the second request must not call the IdP as well")
                    .hasValue(1);

            // Only now may the IdP call return.
            idpCallMayFinish.countDown();
            assertThat(refreshing.get(10, TimeUnit.SECONDS))
                    .isEqualTo(BffSessionService.State.REFRESHED);
        } finally {
            idpCallMayFinish.countDown();
            pool.shutdownNow();
        }
        assertThat(refreshes).hasValue(1);
    }

    @Test
    void aFailedRefreshReleasesTheMarkerSoTheNextRequestCallsTheIdpAgain() {
        BffSession[] stored = {session()};
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);

        AtomicInteger refreshes = new AtomicInteger();
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    if (refreshes.incrementAndGet() == 1) {
                        throw new RefreshFailedException("Refresh token grant refused",
                                new ResourceAccessException("I/O error on POST request",
                                        new IOException("Connection reset by peer")));
                    }
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        // The transient failure keeps the session ...
        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.ACTIVE);
        // ... and must not leave the in-flight marker behind: the next request
        // retries at the IdP instead of silently serving stale tokens.
        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REFRESHED);
        assertThat(refreshes).hasValue(2);
    }

    @Test
    void aRefreshHangingAtTheIdpDoesNotBlockASecondAccessToTheSameSession() throws Exception {
        // The session lock must not be held across the IdP call: while one
        // refresh hangs at the IdP, a second request of the same browser
        // session must still get an answer instead of waiting for the IdP.
        BffSession[] stored = {session()};
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);

        CountDownLatch idpCallStarted = new CountDownLatch(1);
        CountDownLatch idpCallMayFinish = new CountDownLatch(1);
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    idpCallStarted.countDown();
                    try {
                        idpCallMayFinish.await(IDP_HOLD_SECONDS, TimeUnit.SECONDS);
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    }
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        ExecutorService pool = daemonPool();
        try {
            Future<BffSessionService.State> refreshing =
                    pool.submit(() -> service.ensureFresh(httpSession));
            assertThat(idpCallStarted.await(5, TimeUnit.SECONDS))
                    .as("the first request must reach the hanging IdP refresh")
                    .isTrue();

            Future<BffSessionService.State> secondAccess =
                    pool.submit(() -> service.ensureFresh(httpSession));

            // The second access must answer while the refresh still hangs.
            assertThatCode(() -> secondAccess.get(SECOND_ACCESS_BOUND_MILLIS, TimeUnit.MILLISECONDS))
                    .as("a second access must not be blocked for the whole IdP call")
                    .doesNotThrowAnyException();
            // It must serve the request, not end the session because the IdP
            // is slow: a transient error keeps the session.
            assertThat(secondAccess.get()).isEqualTo(BffSessionService.State.ACTIVE);

            idpCallMayFinish.countDown();
            assertThat(refreshing.get(10, TimeUnit.SECONDS))
                    .isEqualTo(BffSessionService.State.REFRESHED);
        } finally {
            idpCallMayFinish.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void aLoginStoredDuringTheInvalidGrantReReadIsNotInvalidated() throws Exception {
        // A failed refresh re-reads the record and then destroys the session.
        // A parallel login stores a new record exactly between that re-read
        // and the destroy. The new login must survive: the session must not
        // be invalidated and load() must return the replacement.
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        CountDownLatch reReadEntered = new CountDownLatch(1);
        CountDownLatch storeReturned = new CountDownLatch(1);
        AtomicInteger reads = new AtomicInteger();
        // The second read is the re-read of the invalid_grant catch. It hands
        // the value it saw to the caller, even though the parallel login may
        // already have stored the replacement while the read was blocked.
        MockHttpSession servletSession = new MockHttpSession() {
            @Override
            public Object getAttribute(String name) {
                Object value = super.getAttribute(name);
                if (BffSessionService.SESSION_ATTRIBUTE.equals(name)
                        && reads.incrementAndGet() == 2) {
                    reReadEntered.countDown();
                    try {
                        storeReturned.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    }
                }
                return value;
            }
        };
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session());

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    throw new RefreshFailedException("Refresh token grant refused",
                            HttpClientErrorException.create(
                                    HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                                    "{\"error\":\"invalid_grant\"}"
                                            .getBytes(StandardCharsets.UTF_8),
                                    StandardCharsets.UTF_8));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        ExecutorService pool = daemonPool();
        try {
            Future<?> login = pool.submit(() -> {
                try {
                    reReadEntered.await(5, TimeUnit.SECONDS);
                    service.store(servletSession, replacement);
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } finally {
                    storeReturned.countDown();
                }
            });

            service.ensureFresh(servletSession);

            login.get(5, TimeUnit.SECONDS);
        } finally {
            storeReturned.countDown();
            pool.shutdownNow();
        }

        assertThat(servletSession.isInvalid())
                .as("the login stored during the re-read must not be invalidated")
                .isFalse();
        assertThat(service.load(servletSession)).isSameAs(replacement);
    }

    private static ExecutorService daemonPool() {
        return Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "session-access");
            thread.setDaemon(true);
            return thread;
        });
    }

    private List<Future<BffSessionService.State>> runBoth(
            BffSessionService service, HttpSession session) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<BffSessionService.State>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return service.ensureFresh(session);
                }));
            }
            start.countDown();
        } finally {
            pool.shutdown();
        }
        return futures;
    }

    /** A JWT-shaped access token whose payload carries the given {@code roles} claim. */
    private static String accessTokenWithRoles(String... roles) {
        String header = base64Url("{\"alg\":\"none\"}");
        String payload = base64Url("{\"roles\":[\"" + String.join("\",\"", roles) + "\"]}");
        return header + "." + payload + ".signature";
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static List<BffSessionService.State> awaitBoth(
            List<Future<BffSessionService.State>> futures) throws Exception {
        List<BffSessionService.State> states = new ArrayList<>();
        for (Future<BffSessionService.State> future : futures) {
            try {
                states.add(future.get(10, TimeUnit.SECONDS));
            } catch (ExecutionException error) {
                throw new AssertionError("request failed with " + error.getCause(), error.getCause());
            }
        }
        return states;
    }
}
