package io.github.mcchaos.distributedcalculator.frontend.otlp;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Per-session mint bound of the OTLP token endpoint (S11, section 3.1 of the
 * fine concept): at most one token per 30 s and at most 30 tokens per rolling
 * hour.
 *
 * <p>The state lives in this single frontend instance, matching the
 * single-instance operating assumption of M4. A session that mints nothing for
 * an hour is pruned from the map.</p>
 */
@Component
public class OtlpMintRateLimiter {

    static final Duration MIN_INTERVAL = Duration.ofSeconds(30);
    static final Duration WINDOW = Duration.ofHours(1);
    static final int MAX_PER_WINDOW = 30;

    private final Clock clock;
    private final Map<String, Deque<Instant>> mints = new ConcurrentHashMap<>();
    // The sweep and the per-session check-and-insert share this lock so a
    // sweep can never drop a queue between its lookup and its first mint.
    private final Object lock = new Object();

    public OtlpMintRateLimiter(Clock clock) {
        this.clock = clock;
    }

    /**
     * Reserves one mint slot for {@code sessionKey}.
     *
     * @return {@code true} if the request is inside both bounds and may mint,
     *         {@code false} if it must be answered with HTTP 429
     */
    public boolean tryAcquire(String sessionKey) {
        Instant now = clock.instant();
        Instant windowStart = now.minus(WINDOW);
        synchronized (lock) {
            // Drop sessions whose last mint left the rolling window before
            // taking the slot, so the map does not grow with every session
            // that ever minted a token.
            mints.forEach((key, times) -> {
                prune(times, windowStart);
                if (times.isEmpty()) {
                    mints.remove(key, times);
                }
            });
            Deque<Instant> times = mints.computeIfAbsent(sessionKey, key -> new ArrayDeque<>());
            prune(times, windowStart);
            if (!times.isEmpty() && times.peekLast().plus(MIN_INTERVAL).isAfter(now)) {
                return false;
            }
            if (times.size() >= MAX_PER_WINDOW) {
                return false;
            }
            times.addLast(now);
            return true;
        }
    }

    private static void prune(Deque<Instant> times, Instant windowStart) {
        while (!times.isEmpty() && !times.peekFirst().isAfter(windowStart)) {
            times.removeFirst();
        }
    }
}
