package io.github.mcchaos.distributedcalculator.frontend.otlp;

import io.github.mcchaos.distributedcalculator.frontend.config.FrontendJwtValidators;
import io.github.mcchaos.distributedcalculator.frontend.soap.TokenExchangeClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.stereotype.Service;

/**
 * Mints the short-lived OTLP browser token from the BFF session.
 *
 * <p>The token is a server-side RFC 8693 exchange of the session's user access
 * token for the collector audience. It is never the API access token: the
 * endpoint rejects a token that equals the session token or whose audience is
 * not exactly {@code otlp-collector} (VC-16 endpoint half, FE-OTLP-NEG). Its
 * lifetime is bounded to the 300 s design value (VC-2).</p>
 */
@Service
public class OtlpTokenService {

    static final Duration MAX_LIFETIME = Duration.ofSeconds(300);

    /** Outcome of {@link #mint(String, String)}. */
    public enum Outcome {
        MINTED,
        RATE_LIMITED,
        UNAVAILABLE
    }

    /** Result of one mint attempt; {@code token} is only set for MINTED. */
    public record MintResult(Outcome outcome, String token, long expiresInSeconds) {

        static MintResult minted(String token, long expiresInSeconds) {
            return new MintResult(Outcome.MINTED, token, expiresInSeconds);
        }

        static MintResult rateLimited() {
            return new MintResult(Outcome.RATE_LIMITED, null, 0);
        }

        static MintResult unavailable() {
            return new MintResult(Outcome.UNAVAILABLE, null, 0);
        }
    }

    private final TokenExchangeClient exchangeClient;
    private final OtlpMintRateLimiter rateLimiter;
    private final Clock clock;

    public OtlpTokenService(TokenExchangeClient exchangeClient,
                            OtlpMintRateLimiter rateLimiter,
                            Clock clock) {
        this.exchangeClient = exchangeClient;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
    }

    /**
     * Reserves a mint slot and exchanges the session token for the collector
     * audience.
     *
     * @param sessionKey     identifies the authenticated session for the bound
     * @param userAccessToken the session's user access token
     */
    public MintResult mint(String sessionKey, String userAccessToken) {
        if (!rateLimiter.tryAcquire(sessionKey)) {
            return MintResult.rateLimited();
        }

        String token;
        try {
            token =
                    exchangeClient.exchange(
                            userAccessToken, FrontendJwtValidators.OTLP_COLLECTOR_AUDIENCE);
        } catch (RuntimeException error) {
            return MintResult.unavailable();
        }

        try {
            OtlpTokenInspector.Claims claims = OtlpTokenInspector.inspect(token);
            if (!claims.hasOnlyAudience(FrontendJwtValidators.OTLP_COLLECTOR_AUDIENCE)) {
                return MintResult.unavailable();
            }
            if (token.equals(userAccessToken)) {
                return MintResult.unavailable();
            }
            if (!claims.expiresAt().isAfter(clock.instant())) {
                return MintResult.unavailable();
            }
            long lifetime = claims.lifetimeSeconds();
            if (lifetime <= 0 || lifetime > MAX_LIFETIME.toSeconds()) {
                return MintResult.unavailable();
            }
            return MintResult.minted(token, lifetime);
        } catch (RuntimeException error) {
            return MintResult.unavailable();
        }
    }
}
