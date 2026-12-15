package io.github.mcchaos.distributedcalculator.frontend.session;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Calls the IdP token endpoint with the {@code refresh_token} grant.
 *
 * <p>The client credential comes from the environment, never from the
 * repository. The refresh token stays server-side.</p>
 */
@Component
public class HttpTokenRefreshClient implements TokenRefreshClient {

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
            Map<String, Object> body = restClient.post()
                    .uri(tokenUri)
                    .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JSON_BODY);
            return toTokenResponse(body);
        } catch (RuntimeException error) {
            throw new RefreshFailedException("Refresh token grant refused", error);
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
