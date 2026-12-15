package io.github.mcchaos.distributedcalculator.frontend.cleanup;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Service identity of the cleanup job: its own {@code cleanup-job} client
 * obtained with the {@code client_credentials} grant.
 *
 * <p>The cleanup job has no user context and never uses a user token. The
 * client secret comes from the environment ({@code IDP_CLEANUP_CLIENT_SECRET}),
 * the token endpoint from {@code IDP_TOKEN_URI}; both are never committed. A
 * token is cached until shortly before its {@code exp}, so one run performs at
 * most one token request. Anything unusable aborts with an
 * {@link IllegalStateException}: there is no fallback to an anonymous or user
 * identity.</p>
 *
 * <p>A client-credentials token carries no {@code sub}. The job therefore
 * requires none; it checks the access-token type ({@code at+jwt}), the
 * {@code cleanup-job} audience and the expiry. User read paths keep demanding
 * a {@code sub} (see the frontend resource-server validators).</p>
 */
final class CleanupServiceIdentity {

    /** Own client of the cleanup job. */
    static final String CLIENT_ID = "cleanup-job";

    /** Overrides {@link #CLIENT_ID}; normally unset. */
    static final String CLIENT_ID_ENV = "IDP_CLEANUP_CLIENT_ID";

    /** Client secret provisioned from the unversioned IdP material. */
    static final String CLIENT_SECRET_ENV = "IDP_CLEANUP_CLIENT_SECRET";

    /** IdP token endpoint; defaults to the in-network Rauthy endpoint. */
    static final String TOKEN_URI_ENV = "IDP_TOKEN_URI";

    static final String DEFAULT_TOKEN_URI = "https://idp:8443/auth/v1/oidc/token";

    static final String CLIENT_CREDENTIALS_GRANT = "client_credentials";

    /** A token this close to its expiry is treated as expired. */
    static final Duration EXPIRY_SKEW = Duration.ofSeconds(30);

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_BODY =
            new ParameterizedTypeReference<>() {
            };

    /** A usable access token and the instant it expires. */
    record ServiceToken(String value, Instant expiresAt) {

        boolean isValid(Instant now) {
            return value != null
                    && !value.isBlank()
                    && expiresAt != null
                    && expiresAt.isAfter(now.plus(EXPIRY_SKEW));
        }
    }

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final Clock clock;

    private ServiceToken cached;

    CleanupServiceIdentity(RestClient.Builder restClientBuilder, String tokenUri, String clientId,
                           String clientSecret, Clock clock) {
        this.restClient = restClientBuilder.build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret =
                clientSecret;
        this.clock = clock;
    }

    /**
     * Builds the identity from the environment.
     *
     * @throws IllegalStateException when the secret is missing
     */
    static CleanupServiceIdentity fromEnvironment() {
        String tokenUri = System.getenv(TOKEN_URI_ENV);
        String provisioned = System.getenv(CLIENT_SECRET_ENV);
        if (provisioned == null || provisioned.isBlank()) {
            throw new IllegalStateException(CLIENT_SECRET_ENV + " is required");
        }
        String clientId = System.getenv(CLIENT_ID_ENV);
        return new CleanupServiceIdentity(
                RestClient.builder(),
                tokenUri == null || tokenUri.isBlank() ? DEFAULT_TOKEN_URI : tokenUri.trim(),
                clientId == null || clientId.isBlank() ? CLIENT_ID : clientId.trim(),
                provisioned,
                Clock.systemUTC());
    }

    /**
     * Returns the cached token or requests a fresh one.
     *
     * @throws IllegalStateException when the request fails or the token is unusable
     */
    synchronized ServiceToken get() {
        Instant now = clock.instant();
        if (cached != null && cached.isValid(now)) {
            return cached;
        }
        cached = request(now);
        return cached;
    }

    private ServiceToken request(Instant now) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", CLIENT_CREDENTIALS_GRANT);

        Map<String, Object> response;
        try {
            response = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                    .body(form)
                    .retrieve()
                    .body(JSON_BODY);
        } catch (RestClientException error) {
            throw new IllegalStateException("cleanup-job token request failed", error);
        }
        String issued = response == null ? null : (String) response.get("access_token");
        Object tokenType = response == null ? null : response.get("token_type");
        if (issued == null
                || issued.isBlank()
                || tokenType == null
                || !"bearer".equalsIgnoreCase(tokenType.toString())) {
            throw new IllegalStateException("cleanup-job token endpoint returned no usable access token");
        }
        return validate(issued, now);
    }

    /**
     * Checks the token the job just received: a signed JWT with
     * {@code typ: at+jwt}, the {@code cleanup-job} audience and a future
     * {@code exp}. A {@code sub} is deliberately not required.
     *
     * @throws IllegalStateException when the token is not a usable service token
     */
    static ServiceToken validate(String token, Instant now) {
        SignedJWT jwt;
        try {
            jwt = SignedJWT.parse(token);
        } catch (ParseException error) {
            throw new IllegalStateException("cleanup-job token is not a JWT", error);
        }
        if (!"at+jwt".equals(jwt.getHeader().getType() == null ? "" : jwt.getHeader().getType().toString())) {
            throw new IllegalStateException("cleanup-job token is not an access token (typ at+jwt)");
        }
        JWTClaimsSet claims;
        try {
            claims = jwt.getJWTClaimsSet();
        } catch (ParseException error) {
            throw new IllegalStateException("cleanup-job token is not readable", error);
        }
        Instant expiresAt = claims.getExpirationTime() == null
                ? null
                : claims.getExpirationTime().toInstant();
        if (expiresAt == null || !expiresAt.isAfter(now)) {
            throw new IllegalStateException("cleanup-job token is expired");
        }
        List<String> audience = claims.getAudience();
        if (audience == null || !audience.contains(CLIENT_ID)) {
            throw new IllegalStateException("cleanup-job token does not carry the " + CLIENT_ID + " audience");
        }
        return new ServiceToken(token, expiresAt);
    }
}
