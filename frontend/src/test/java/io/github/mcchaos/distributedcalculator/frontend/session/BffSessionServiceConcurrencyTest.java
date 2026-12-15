package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpSession;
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

/**
 * Two requests of the same browser session hitting {@link BffSessionService#ensureFresh}
 * at the same time must neither fail the request nor act twice.
 */
class BffSessionServiceConcurrencyTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");
    private static final long RENDEZVOUS_MILLIS = 500;

    private final SessionPolicy policy = new SessionPolicy();
    private final HttpSession httpSession = mock(HttpSession.class);

    private static BffSession session() {
        return new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                START, START.plusSeconds(3600), "refresh-1", "id-1", START, START);
    }

    @Test
    void concurrentRequestsAtTheBoundInvalidateOnceAndDoNotFail() throws Exception {
        BffSession[] stored = {session()};
        AtomicInteger invalidations = new AtomicInteger();
        CountDownLatch bothLoaded = new CountDownLatch(2);
        CountDownLatch secondInvalidation = new CountDownLatch(1);

        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE)).thenAnswer(invocation -> {
            if (invalidations.get() > 0) {
                return null;
            }
            // Both requests must read the same still-valid session record,
            // exactly as they do when they arrive together.
            bothLoaded.countDown();
            bothLoaded.await(RENDEZVOUS_MILLIS, TimeUnit.MILLISECONDS);
            return stored[0];
        });
        doAnswer(invocation -> {
            if (invalidations.incrementAndGet() > 1) {
                // A real container rejects the second invalidation of the
                // same session with an IllegalStateException (HTTP 500).
                secondInvalidation.countDown();
                throw new IllegalStateException("Session already invalidated");
            }
            secondInvalidation.await(RENDEZVOUS_MILLIS, TimeUnit.MILLISECONDS);
            return null;
        }).when(httpSession).invalidate();

        // The idle bound is reached: every request must end the session.
        Instant now = START.plusSeconds(3600);
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    throw new AssertionError("must not refresh at the bound");
                },
                Clock.fixed(now, ZoneOffset.UTC));

        awaitBoth(runBoth(service));

        assertThat(invalidations).hasValue(1);
    }

    @Test
    void concurrentRequestsAtTheRefreshThresholdRefreshOnceAndDoNotFail() throws Exception {
        BffSession[] stored = {session()};
        AtomicInteger refreshes = new AtomicInteger();
        CountDownLatch secondRefresh = new CountDownLatch(1);

        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);

        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    int call = refreshes.incrementAndGet();
                    if (call == 1) {
                        // Hold the first refresh until the second request has
                        // entered it as well: both would rotate with refresh-1.
                        try {
                            secondRefresh.await(RENDEZVOUS_MILLIS, TimeUnit.MILLISECONDS);
                        } catch (InterruptedException error) {
                            Thread.currentThread().interrupt();
                        }
                    } else {
                        secondRefresh.countDown();
                    }
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-" + call, null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        awaitBoth(runBoth(service));

        assertThat(refreshes).hasValue(1);
    }

    private List<Future<BffSessionService.State>> runBoth(BffSessionService service) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<BffSessionService.State>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return service.ensureFresh(httpSession);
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

    private static void awaitBoth(List<Future<BffSessionService.State>> futures) throws Exception {
        for (Future<BffSessionService.State> future : futures) {
            try {
                future.get(10, TimeUnit.SECONDS);
            } catch (ExecutionException error) {
                throw new AssertionError("request failed with " + error.getCause(), error.getCause());
            }
        }
    }
}
