package io.github.mcchaos.distributedcalculator.operator.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Acquires and caches this operator service's OTLP token for the collector.
 *
 * <p>It is the same {@code client_credentials} acquisition the backend already
 * uses for its service hops, only with the collector as resource and no scope
 * (ADR-014: the collector checks the audience only). The token is reused until
 * shortly before expiry.</p>
 *
 * <p>Telemetry must never affect the calculation, so every failure yields
 * {@code null}: the exporters then send no Authorization header and the
 * collector drops the request silently.</p>
 */
final class OtlpCollectorToken implements Supplier<String> {

    private static final String CLIENT_CREDENTIALS_GRANT = "client_credentials";
    private static final String BEARER = "bearer";
    private static final String COLLECTOR_AUDIENCE = "otlp-collector";
    private static final Duration DESIGN_LIFETIME = Duration.ofSeconds(300);
    private static final Duration MAX_REFRESH_MARGIN = Duration.ofSeconds(5);

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final Clock clock;

    private CachedToken cached;

    OtlpCollectorToken(RestClient.Builder restClientBuilder, String tokenUri,
                       String clientId, String clientSecret, Clock clock) {
        this.restClient = restClientBuilder.build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.clock = clock;
    }

    @Override
    public synchronized String get() {
        Instant now = clock.instant();
        CachedToken current = cached;
        if (current != null && now.isBefore(current.refreshAt())) {
            return current.value();
        }
        try {
            CachedToken fetched = acquire(now);
            cached = fetched;
            return fetched.value();
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private CachedToken acquire(Instant now) {
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalStateException("No client secret configured for the OTLP token");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", CLIENT_CREDENTIALS_GRANT);
        // Rauthy takes the target audience from `resource`; ADR-014 assigns no
        // scope to the OTLP endpoint, so none is requested.
        form.add("resource", COLLECTOR_AUDIENCE);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        TokenResponse response = restClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TokenResponse.class);
        if (response == null
                || response.accessToken() == null
                || response.accessToken().isBlank()
                || response.tokenType() == null
                || !BEARER.equalsIgnoreCase(response.tokenType())) {
            throw new IllegalStateException("OTLP token response carried no usable bearer token");
        }

        Duration lifetime = response.expiresIn() != null && response.expiresIn() > 0
                ? Duration.ofSeconds(response.expiresIn())
                : DESIGN_LIFETIME;
        Duration margin = lifetime.compareTo(MAX_REFRESH_MARGIN) > 0
                ? MAX_REFRESH_MARGIN
                : lifetime.dividedBy(2);
        return new CachedToken(response.accessToken(), now.plus(lifetime).minus(margin));
    }

    /** Token-endpoint response fields that decide usability and cache expiry. */
    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType,
            @JsonProperty("expires_in") Long expiresIn) {
    }

    private record CachedToken(String value, Instant refreshAt) {
    }
}
