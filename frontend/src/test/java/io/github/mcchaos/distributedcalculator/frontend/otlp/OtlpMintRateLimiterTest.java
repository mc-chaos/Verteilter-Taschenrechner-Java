package io.github.mcchaos.distributedcalculator.frontend.otlp;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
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
}
