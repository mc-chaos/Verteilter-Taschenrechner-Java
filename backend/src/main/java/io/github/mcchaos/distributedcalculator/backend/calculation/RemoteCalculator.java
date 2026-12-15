package io.github.mcchaos.distributedcalculator.backend.calculation;

import io.github.mcchaos.distributedcalculator.contract.CalculationRequest;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import java.math.BigInteger;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Routes a calculation to the operator service responsible for it.
 *
 * <p>Only the four fixed operator names are ever mapped to a client, so a
 * request can never select an arbitrary URL. The HTTP call is bounded by the
 * configured timeout for connect and read, so the worst case is twice the
 * timeout (2 s at the default 1 s), well below the 4 s JMS reply budget.
 * Transport failures, 5xx answers and empty or unparseable bodies become the
 * generic {@code SERVICE_UNAVAILABLE}; a 4xx answer carrying a valid error
 * code (or a 2xx answer carrying one) keeps that business code, matching the
 * local path. An operator without a destination is {@code UNKNOWN_OPERATOR}.</p>
 *
 * <p>When a {@link ServiceTokenProvider} is supplied, every operator call
 * carries its cached service token as {@code Authorization: Bearer}. A failed
 * or empty acquisition fails the call as {@code SERVICE_UNAVAILABLE} before
 * the request is sent; there is no unauthenticated or user-token fallback.</p>
 */
public class RemoteCalculator implements Calculator {

    static final Set<String> ALLOWED_OPERATORS = Set.of("add", "sub", "mul", "div");

    private final Map<String, RestClient> clients;
    private final ServiceTokenProvider tokenProvider;

    /**
     * Unauthenticated client for in-process use and legacy tests. Production
     * wiring always uses the constructor with a {@link ServiceTokenProvider}.
     */
    public RemoteCalculator(Map<String, String> baseUrls, Duration timeout) {
        this(baseUrls, timeout, null, null);
    }

    public RemoteCalculator(Map<String, String> baseUrls, Duration timeout,
                            ServiceTokenProvider tokenProvider) {
        this(baseUrls, timeout, tokenProvider, null);
    }

    /**
     * @param sslBundle client bundle for the operator hop, or {@code null} for
     *                  plain HTTP (the default profile)
     */
    public RemoteCalculator(Map<String, String> baseUrls, Duration timeout,
                            ServiceTokenProvider tokenProvider, SslBundle sslBundle) {
        this.tokenProvider = tokenProvider;
        HttpClientSettings settings =
                HttpClientSettings.defaults().withTimeouts(timeout, timeout);
        if (sslBundle != null) {
            // A bundle only protects an HTTPS hop. An http:// target would
            // silently fall back to plaintext, so the misconfiguration fails
            // here at startup instead.
            for (Map.Entry<String, String> entry : baseUrls.entrySet()) {
                String baseUrl = entry.getValue();
                if (baseUrl != null && !baseUrl.isBlank() && !isHttps(baseUrl)) {
                    throw new IllegalArgumentException(
                            "mTLS is configured but operator '" + entry.getKey()
                                    + "' points to a non-HTTPS URL: " + baseUrl);
                }
            }
            settings = settings.withSslBundle(sslBundle);
        }
        ClientHttpRequestFactory requestFactory =
                ClientHttpRequestFactoryBuilder.simple().build(settings);

        Map<String, RestClient> built = new HashMap<>();
        for (String operator : ALLOWED_OPERATORS) {
            String baseUrl = baseUrls.get(operator);
            if (baseUrl != null && !baseUrl.isBlank()) {
                built.put(operator, RestClient.builder()
                        .baseUrl(baseUrl)
                        .requestFactory(requestFactory)
                        .build());
            }
        }
        this.clients = Map.copyOf(built);
    }

    @Override
    public CalculationService.Evaluation evaluate(String a, String b, String operator) {
        RestClient client = clients.get(operator);
        if (client == null) {
            throw new CalculationException("UNKNOWN_OPERATOR");
        }

        String bearer = serviceToken();
        RawResponse raw;
        try {
            raw = client.post()
                    .uri("/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (bearer != null) {
                            headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + bearer);
                        }
                    })
                    .body(new CalculationRequest(a, b, operator))
                    .exchange((request, response) ->
                            new RawResponse(response.getStatusCode().value(),
                                    response.getBody().readAllBytes()));
        } catch (RestClientException error) {
            throw new CalculationException("SERVICE_UNAVAILABLE");
        }

        CalculationResponse response = parse(raw.body());
        if (raw.status() >= 200 && raw.status() < 300) {
            if (response != null && response.errorCode() != null) {
                throw new CalculationException(response.errorCode());
            }
            if (response == null || response.result() == null) {
                throw new CalculationException("SERVICE_UNAVAILABLE");
            }
            try {
                return new CalculationService.Evaluation(
                        new BigInteger(a), new BigInteger(b), operator, response.result());
            } catch (NumberFormatException error) {
                throw new CalculationException("SERVICE_UNAVAILABLE");
            }
        }

        if (raw.status() >= 400 && raw.status() < 500
                && response != null && response.errorCode() != null) {
            throw new CalculationException(response.errorCode());
        }
        throw new CalculationException("SERVICE_UNAVAILABLE");
    }

    /**
     * Returns the service token for the operator call or fails the call.
     *
     * <p>There is no fallback: a missing provider, a failed acquisition and a
     * blank token all become {@code SERVICE_UNAVAILABLE} before any request is
     * sent, so the operator never sees an unauthenticated or user-token call.</p>
     */
    private String serviceToken() {
        if (tokenProvider == null) {
            return null;
        }
        String token;
        try {
            token =
                    tokenProvider.token();
        } catch (ServiceTokenException error) {
            throw new CalculationException("SERVICE_UNAVAILABLE");
        }
        if (token == null || token.isBlank()) {
            throw new CalculationException("SERVICE_UNAVAILABLE");
        }
        return token;
    }

    private static boolean isHttps(String url) {
        String value = url.trim();
        return value.regionMatches(true, 0, "https://", 0, "https://".length());
    }

    private static CalculationResponse parse(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return JsonMapper.shared().readValue(body, CalculationResponse.class);
        } catch (RuntimeException error) {
            return null;
        }
    }

    private record RawResponse(int status, byte[] body) {
    }
}
