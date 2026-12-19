package io.github.mcchaos.distributedcalculator.frontend.otlp;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Keeps the newest OTLP token minted by {@link OtlpTokenService} so the
 * frontend's own OTLP exporters can reuse it.
 *
 * <p>The browser token acquisition stays the single source: this holder does
 * not mint anything. A token is only used while it is valid; otherwise the
 * exporters send no Authorization header and the collector drops the
 * telemetry, exactly like an expired browser token.</p>
 */
@Component
public class OtlpTokenHolder {

    /** A token this close to expiry is treated as expired. */
    static final Duration EXPIRY_SKEW = Duration.ofSeconds(5);

    private final Clock clock;
    private volatile Token token;

    public OtlpTokenHolder(Clock clock) {
        this.clock = clock;
    }

    /** Stores a freshly minted token; called by the OTLP token controller. */
    public void store(String value, long expiresInSeconds) {
        if (value == null || value.isBlank() || expiresInSeconds <= 0) {
            return;
        }
        Instant expiresAt = clock.instant()
                .plusSeconds(expiresInSeconds)
                .minus(EXPIRY_SKEW);
        token = new Token(value, expiresAt);
    }

    /** @return the token if it is still valid, otherwise {@code null} */
    public String current() {
        Token current = token;
        return current != null && current.expiresAt().isAfter(clock.instant())
                ? current.value()
                : null;
    }

    private record Token(String value, Instant expiresAt) {
    }
}
