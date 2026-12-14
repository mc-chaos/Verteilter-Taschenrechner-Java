package io.github.mcchaos.distributedcalculator.frontend.otlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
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

    @SuppressWarnings("unchecked")
    private Map<String, ?> mints() throws Exception {
        Field field = OtlpMintRateLimiter.class.getDeclaredField("mints");
        field.setAccessible(true);
        return (Map<String, ?>) field.get(limiter);
    }
}
