package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
    /** How long the fake IdP hangs at most, so a broken test cannot hang forever. */
    private static final long IDP_HOLD_SECONDS = 30;
    /** Generous bound: it proves a finite timeout exists, not its exact value. */
    private static final long REFRESH_BOUND_SECONDS = 10;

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

    @Test
    void theRefreshCallGivesUpOnASilentIdpInsteadOfWaitingForever() throws Exception {
        // The IdP accepts the connection but never answers. The refresh client
        // must enforce a finite timeout itself: the RestClient.Builder it gets
        // is a plain builder, so a timeout only in some other wiring would not
        // protect this call. The bound is generous on purpose: it only proves
        // that a timeout exists, not its exact value.
        CountDownLatch releaseResponse = new CountDownLatch(1);
        InetAddress loopback = InetAddress.getLoopbackAddress();
        HttpServer idp = HttpServer.create(new InetSocketAddress(loopback, 0), 0);
        idp.createContext("/token", exchange -> {
            try {
                exchange.getRequestBody().readAllBytes();
                releaseResponse.await(IDP_HOLD_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        idp.start();

        ExecutorService caller = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "refresh-caller");
            thread.setDaemon(true);
            return thread;
        });
        String host = loopback.getHostAddress();
        if (host.indexOf(':') >= 0) {
            // An IPv6 literal has to be bracketed in a URL.
            host = "[" + host + "]";
        }
        HttpTokenRefreshClient client = new HttpTokenRefreshClient(
                RestClient.builder(),
                "http://" + host + ":" + idp.getAddress().getPort() + "/token",
                CLIENT_ID, CLIENT_SECRET);
        try {
            Future<?> refresh = caller.submit(() -> client.refresh("refresh-token"));

            assertThatThrownBy(() -> refresh.get(REFRESH_BOUND_SECONDS, TimeUnit.SECONDS))
                    .as("a silent IdP must end in a timeout, not in an endless wait")
                    .isInstanceOf(ExecutionException.class)
                    .hasCauseInstanceOf(RefreshFailedException.class);
        } finally {
            releaseResponse.countDown();
            idp.stop(0);
            caller.shutdownNow();
        }
    }
}
