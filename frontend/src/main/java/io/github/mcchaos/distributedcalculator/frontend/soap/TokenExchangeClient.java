package io.github.mcchaos.distributedcalculator.frontend.soap;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Exchanges the signed-in user's access token for a backend-audience token
 * (RFC 8693) at the IdP token endpoint.
 *
 * <p>The exchange is performed per SOAP call and the result is never cached:
 * the exchanged token has a short lifetime (design value 300 s, VC-2) and is
 * used once. A failed exchange or an unusable response raises
 * {@link TokenExchangeException}; there is no fallback (FR-50, H4).</p>
 */
@Component
public class TokenExchangeClient {

    static final String TOKEN_EXCHANGE_GRANT = "urn:ietf:params:oauth:grant-type:token-exchange";
    static final String ACCESS_TOKEN_TYPE = "urn:ietf:params:oauth:token-type:access_token";

    private final RestClient restClient;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    public TokenExchangeClient(RestClient.Builder restClientBuilder,
                               @Value("${calculator.idp.token-uri}") String tokenUri,
                               @Value("${calculator.idp.client-id}") String clientId,
                               @Value("${calculator.idp.client-secret}") String clientSecret) {
        this.restClient = restClientBuilder.build();
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret =
                clientSecret;
    }

    /**
     * Exchanges {@code userToken} for a token with audience {@code backend}.
     *
     * @return the exchanged access token, never blank
     * @throws TokenExchangeException if the exchange fails or yields no usable token
     */
    public String exchangeForBackend(String userToken) {
        return exchange(userToken, "backend");
    }

    /**
     * Exchanges {@code userToken} for a token carrying exactly {@code audience}.
     *
     * @return the exchanged access token, never blank
     * @throws TokenExchangeException if the exchange fails or yields no usable token
     */
    public String exchange(String userToken, String audience) {
        if (userToken == null || userToken.isBlank()) {
            throw new TokenExchangeException("No user access token available for exchange");
        }
        if (audience == null || audience.isBlank()) {
            throw new TokenExchangeException("No audience available for exchange");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", TOKEN_EXCHANGE_GRANT);
        form.add("subject_token", userToken);
        form.add("subject_token_type", ACCESS_TOKEN_TYPE);
        form.add("requested_token_type", ACCESS_TOKEN_TYPE);
        form.add("audience", audience);

        TokenExchangeResponse response;
        try {
            response = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .headers(headers -> headers.setBasicAuth(clientId, clientSecret))
                    .body(form)
                    .retrieve()
                    .body(TokenExchangeResponse.class);
        } catch (RestClientException error) {
            throw new TokenExchangeException("Token exchange request failed", error);
        }
        if (response == null
                || response.accessToken() == null
                || response.accessToken().isBlank()
                || response.tokenType() == null
                || !"bearer".equalsIgnoreCase(response.tokenType())) {
            throw new TokenExchangeException("Token exchange returned no usable access token");
        }
        return response.accessToken();
    }

    /** Token-endpoint response fields that decide usability. */
    record TokenExchangeResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type") String tokenType) {
    }
}
