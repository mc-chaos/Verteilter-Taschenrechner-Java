package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HttpTokenRefreshClientTest {

    private static final String TOKEN_URI = "https://idp:8443/auth/v1/oidc/token";
    private static final String CLIENT_ID = "frontend";
    private static final String CLIENT_SECRET = "s3cret";

    private MockRestServiceServer server;
    private RestClient.Builder builder;

    @BeforeEach
    void setUp() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    private HttpTokenRefreshClient client(String clientSecret) {
        return new HttpTokenRefreshClient(builder, TOKEN_URI, CLIENT_ID, clientSecret);
    }

    private static String basic(String user, String password) {
        return "Basic " + Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsAMissingClientSecretWithoutCallingTheIdp() {
        server.expect(never(), requestTo(TOKEN_URI));
        HttpTokenRefreshClient client = client(null);

        assertThatThrownBy(() -> client.refresh("refresh-token"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("calculator.idp.client-secret is required for the refresh-token grant");
        server.verify();
    }

    @Test
    void rejectsABlankClientSecretWithoutCallingTheIdp() {
        server.expect(never(), requestTo(TOKEN_URI));
        HttpTokenRefreshClient client = client("   ");

        assertThatThrownBy(() -> client.refresh("refresh-token"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("calculator.idp.client-secret is required for the refresh-token grant");
        server.verify();
    }

    @Test
    void usesBasicAuthWithClientIdAndSecret() {
        server.expect(requestTo(TOKEN_URI))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", basic(CLIENT_ID, CLIENT_SECRET)))
                .andRespond(withSuccess(
                        "{\"access_token\":\"new-access\",\"refresh_token\":\"new-refresh\"}",
                        MediaType.APPLICATION_JSON));
        HttpTokenRefreshClient client = client(CLIENT_SECRET);

        TokenResponse response = client.refresh("refresh-token");

        assertThat(response.accessToken()).isEqualTo("new-access");
        assertThat(response.refreshToken()).isEqualTo("new-refresh");
        server.verify();
    }
}
