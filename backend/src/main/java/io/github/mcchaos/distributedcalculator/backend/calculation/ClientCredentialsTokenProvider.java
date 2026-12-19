package io.github.mcchaos.distributedcalculator.backend.calculation;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Acquires and caches the backend's {@code client_credentials} token for the
 * operator-service hop.
 *
 * <p>The token carries audience {@code operator-service} and scope
 * {@code operator:invoke} (binding scope name; Rauthy rejects dots) and has a
 * design lifetime of 300 s. It is kept in memory only and reused until shortly
 * before expiry; an expired or missing token is fetched again on the next
 * call. A failed acquisition raises {@link ServiceTokenException} instead of
 * returning an empty token, so no unauthenticated or user-token request can
 * follow (FR-50).</p>
 */
public class ClientCredentialsTokenProvider implements ServiceTokenProvider {

    static final String CLIENT_CREDENTIALS_GRANT = "client_credentials";
    static final String BEARER = "bearer";
    static final Duration DESIGN_LIFETIME = Duration.ofSeconds(300);
    static final Duration MAX_REFRESH_MARGIN = Duration.ofSeconds(5);

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final String audience;
    private final String scope;
    private final Clock clock;

    private CachedToken cached;

    public ClientCredentialsTokenProvider(RestClient.Builder restClientBuilder,
                                          String tokenUri,
                                          String clientId,
                                          String clientSecret,
                                          String audience,
                                          String scope,
                                          Clock clock) {
        this.restClient = restClientBuilder.build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret =
                clientSecret;
        this.audience = audience;
        this.scope = scope;
        this.clock = clock;
    }

    @Override
    public synchronized String token() {
        Instant now = clock.instant();
        CachedToken current = cached;
        if (current != null && now.isBefore(current.refreshAt())) {
            return current.value();
        }
        CachedToken fetched = acquire(now);
        cached = fetched;
        return fetched.value();
    }

    private CachedToken acquire(Instant now) {
        if (clientSecret == null || clientSecret.isBlank()) {
            throw new ServiceTokenException("No client secret configured for the service token");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", CLIENT_CREDENTIALS_GRANT);
        if (scope != null && !scope.isBlank()) {
            form.add("scope", scope);
        }
        // Rauthy reads the client credentials from the form body and takes
        // the target audience from `resource` (proven against the stack).
        form.add("resource", audience);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        TokenResponse response;
        try {
            response = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientException error) {
            throw new ServiceTokenException("Service token request failed", error);
        }
        if (response == null
                || response.accessToken() == null
                || response.accessToken().isBlank()
                || response.tokenType() == null
                || !BEARER.equalsIgnoreCase(response.tokenType())) {
            throw new ServiceTokenException("Service token response carried no usable bearer token");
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
