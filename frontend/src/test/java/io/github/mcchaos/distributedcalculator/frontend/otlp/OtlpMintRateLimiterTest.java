package io.github.mcchaos.distributedcalculator.frontend.otlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class OtlpMintRateLimiterTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");

    private final AtomicReference<Instant> now = new AtomicReference<>(START);
    private final Clock clock = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    };
    private final OtlpMintRateLimiter limiter = new OtlpMintRateLimiter(clock);

    @Test
    void allowsOneMintPerThirtySeconds() {
        assertThat(limiter.tryAcquire("session-1")).isTrue();

        now.set(START.plusSeconds(29));
        assertThat(limiter.tryAcquire("session-1")).isFalse();

        now.set(START.plusSeconds(30));
        assertThat(limiter.tryAcquire("session-1")).isTrue();
    }

    @Test
    void boundsToThirtyMintsPerRollingHour() {
        Instant time = START;
        for (int i = 0; i < 30; i++) {
            now.set(time);
            assertThat(limiter.tryAcquire("session-1")).isTrue();
            time = time.plusSeconds(31);
        }

        now.set(time);
        assertThat(limiter.tryAcquire("session-1")).isFalse();

        // The first mint leaves the rolling window after one hour.
        now.set(START.plusSeconds(3600));
        assertThat(limiter.tryAcquire("session-1")).isTrue();
    }

    @Test
    void boundsArePerSession() {
        assertThat(limiter.tryAcquire("session-1")).isTrue();
        assertThat(limiter.tryAcquire("session-2")).isTrue();
    }

    @Test
    void sweepRemovesExpiredSessionKeyFromMap() throws Exception {
        assertThat(limiter.tryAcquire("session-1")).isTrue();
        assertThat(mints()).containsKey("session-1");

        // One hour and one second later the mint of session-1 left the
        // rolling window; the next request sweeps it out of the map.
        now.set(START.plusSeconds(3601));
        assertThat(limiter.tryAcquire("session-2")).isTrue();

        assertThat(mints()).doesNotContainKey("session-1").containsKey("session-2");
    }

    @Test
    void concurrentSweepAndMintLoseNoMint() throws Exception {
        // Sessions whose mints all left the rolling window: the next request
        // sweeps them out of the map while the fresh mints arrive.
        for (int i = 0; i < 200; i++) {
            assertThat(limiter.tryAcquire("expired-" + i)).isTrue();
        }
        now.set(START.plusSeconds(3601));

        int freshMints = 64;
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < freshMints; i++) {
            String key = "fresh-" + i;
            results.add(pool.submit(() -> {
                start.await();
                return limiter.tryAcquire(key);
            }));
        }
        start.countDown();
        pool.shutdown();
        assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();

        for (Future<Boolean> result : results) {
            assertThat(result.get()).isTrue();
        }
        Map<String, ?> mintsMap = mints();
        assertThat(mintsMap.keySet()).noneMatch(key -> key.startsWith("expired-"));
        for (int i = 0; i < freshMints; i++) {
            assertThat((Deque<?>) mintsMap.get("fresh-" + i)).hasSize(1);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, ?> mints() throws Exception {
        Field field = OtlpMintRateLimiter.class.getDeclaredField("mints");
        field.setAccessible(true);
        return (Map<String, ?>) field.get(limiter);
    }
}
