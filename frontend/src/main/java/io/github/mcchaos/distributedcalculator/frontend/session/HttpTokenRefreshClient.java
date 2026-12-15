package io.github.mcchaos.distributedcalculator.frontend.session;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Calls the IdP token endpoint with the {@code refresh_token} grant.
 *
 * <p>The client credential comes from the environment, never from the
 * repository. The refresh token stays server-side.</p>
 */
@Component
public class HttpTokenRefreshClient implements TokenRefreshClient {

    /**
     * Hard deadline for one token request. A silent IdP must not block the
     * request (and thereby a session access) forever; a timeout is a
     * transient error that keeps the session.
     */
    static final Duration CALL_TIMEOUT = Duration.ofSeconds(5);

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_BODY =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    public HttpTokenRefreshClient(RestClient.Builder restClientBuilder,
                                  @Value("${calculator.idp.token-uri}") String tokenUri,
                                  @Value("${calculator.idp.client-id}") String clientId,
                                  @Value("${calculator.idp.client-secret:}") String clientSecret) {
        this.restClient = restClientBuilder.build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret =
                clientSecret;
    }

    @Override
    public TokenResponse refresh(String refreshToken) {
        if (clientSecret == null || clientSecret.isBlank()) {
            // Fail closed: this workload is a confidential client (invariant I3).
            // Without its own secret it must not continue as a public client.
            throw new IllegalStateException(
                    "calculator.idp.client-secret is required for the refresh-token grant");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);

        try {
            return toTokenResponse(callTokenEndpoint(form));
        } catch (RuntimeException error) {
            throw new RefreshFailedException("Refresh token grant refused", error);
        }
    }

    /**
     * Runs the token request with a hard deadline.
     *
     * <p>The {@link RestClient.Builder} is caller-owned and may already carry a
     * request factory (a test binds a mock server to it), so the timeout is not
     * installed by replacing that factory. The call runs on a virtual thread
     * and the caller stops waiting after {@link #CALL_TIMEOUT}: a silent IdP
     * can neither block the request nor the session lock forever. The worker is
     * interrupted on timeout, which aborts a pending JDK HttpClient exchange.</p>
     */
    private Map<String, Object> callTokenEndpoint(MultiValueMap<String, String> form) {
        FutureTask<Map<String, Object>> call = new FutureTask<>(() -> restClient.post()
                .uri(tokenUri)
                .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JSON_BODY));
        Thread.ofVirtual().name("idp-token-refresh").start(call);
        try {
            return call.get(CALL_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeout) {
            call.cancel(true);
            throw new ResourceAccessException(
                    "The IdP token endpoint did not answer within " + CALL_TIMEOUT,
                    new SocketTimeoutException("Read timed out"));
        } catch (InterruptedException interrupted) {
            call.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while refreshing at the IdP", interrupted);
        } catch (ExecutionException failed) {
            Throwable cause = failed.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Refresh call failed", cause);
        }
    }

    private static TokenResponse toTokenResponse(Map<String, Object> body) {
        if (body == null || body.get("access_token") == null) {
            throw new RefreshFailedException("Token response without access token", null);
        }
        Instant issuedAt = Instant.now();
        long expiresIn = body.get("expires_in") instanceof Number number
                ? number.longValue()
                : 3600L;
        return new TokenResponse(
                (String) body.get("access_token"),
                (String) body.get("refresh_token"),
                (String) body.get("id_token"),
                issuedAt,
                issuedAt.plus(Duration.ofSeconds(expiresIn)));
    }
}
