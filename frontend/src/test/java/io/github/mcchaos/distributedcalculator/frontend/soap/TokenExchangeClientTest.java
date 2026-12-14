package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TokenExchangeClientTest {

    private static final String TOKEN_URI = "https://idp:8443/auth/v1/oidc/token";

    private MockRestServiceServer server;
    private TokenExchangeClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TokenExchangeClient(builder, TOKEN_URI, "frontend", "secret");
    }

    @Test
    void exchangesUserTokenForBackendAudience() {
        server.expect(requestTo(TOKEN_URI))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", startsWith("Basic ")))
                .andExpect(content().formDataContains(Map.of(
                        "grant_type", TokenExchangeClient.TOKEN_EXCHANGE_GRANT,
                        "subject_token", "user-token",
                        "subject_token_type", TokenExchangeClient.ACCESS_TOKEN_TYPE,
                        "requested_token_type", TokenExchangeClient.ACCESS_TOKEN_TYPE,
                        "audience", "backend")))
                .andRespond(withSuccess(
                        "{\"access_token\":\"backend-token\",\"token_type\":\"Bearer\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.exchangeForBackend("user-token")).isEqualTo("backend-token");
        server.verify();
    }

    @Test
    void rejectsFailedExchange() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withBadRequest());

        assertThatThrownBy(() -> client.exchangeForBackend("user-token"))
                .isInstanceOf(TokenExchangeException.class);
        server.verify();
    }

    @Test
    void rejectsResponseWithoutAccessToken() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withSuccess("{\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.exchangeForBackend("user-token"))
                .isInstanceOf(TokenExchangeException.class);
    }

    @Test
    void rejectsBlankAccessToken() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withSuccess(
                        "{\"access_token\":\"  \",\"token_type\":\"Bearer\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.exchangeForBackend("user-token"))
                .isInstanceOf(TokenExchangeException.class);
    }

    @Test
    void rejectsNonBearerTokenType() {
        server.expect(requestTo(TOKEN_URI))
                .andRespond(withSuccess(
                        "{\"access_token\":\"backend-token\",\"token_type\":\"N_A\"}",
                        MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.exchangeForBackend("user-token"))
                .isInstanceOf(TokenExchangeException.class);
    }

    @Test
    void rejectsBlankUserTokenWithoutCallingTheIdp() {
        assertThatThrownBy(() -> client.exchangeForBackend(" "));

        server.verify();
    }
}
