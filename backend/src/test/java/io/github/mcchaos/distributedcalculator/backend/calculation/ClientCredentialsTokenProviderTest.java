package io.github.mcchaos.distributedcalculator.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class ClientCredentialsTokenProviderTest {

    private static final String CLIENT_ID = "backend";
    private static final String CLIENT_CREDENTIAL = "test-credential";

    private final List<HttpServer> servers = new CopyOnWriteArrayList<>();

    @AfterEach
    void stopServers() {
        servers.forEach(server -> server.stop(0));
    }

    @Test
    void acquiresClientCredentialsTokenForOperatorServiceAndCachesIt() throws IOException {
        List<String> bodies = new CopyOnWriteArrayList<>();
        List<String> authorizations = new CopyOnWriteArrayList<>();
        HttpServer tokenEndpoint = tokenServer(exchange -> {
            bodies.add(body(exchange));
            authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, "{\"access_token\":\"svc-1\",\"token_type\":\"bearer\",\"expires_in\":300}");
        });
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, new MutableClock());

        assertThat(provider.token()).isEqualTo("svc-1");
        assertThat(provider.token()).isEqualTo("svc-1");

        assertThat(bodies).singleElement().asString()
                .contains("grant_type=client_credentials")
                .contains("scope=operator%3Ainvoke")
                .contains("audience=operator-service");
        String expectedBasic = Base64.getEncoder().encodeToString(
                (CLIENT_ID + ":" + CLIENT_CREDENTIAL).getBytes(StandardCharsets.UTF_8));
        assertThat(authorizations).singleElement().isEqualTo("Basic " + expectedBasic);
    }

    @Test
    void refreshesShortlyBeforeExpiry() throws IOException {
        AtomicReference<String> nextToken = new AtomicReference<>("svc-1");
        HttpServer tokenEndpoint = tokenServer(exchange ->
                respond(exchange, 200, "{\"access_token\":\"" + nextToken.get()
                        + "\",\"token_type\":\"bearer\",\"expires_in\":300}"));
        MutableClock clock = new MutableClock();
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, clock);

        assertThat(provider.token()).isEqualTo("svc-1");
        nextToken.set("svc-2");

        clock.advanceSeconds(294);
        assertThat(provider.token()).isEqualTo("svc-1");
        clock.advanceSeconds(2);
        assertThat(provider.token()).isEqualTo("svc-2");
    }

    @Test
    void refreshesAfterExpiry() throws IOException {
        AtomicReference<String> nextToken = new AtomicReference<>("svc-1");
        HttpServer tokenEndpoint = tokenServer(exchange ->
                respond(exchange, 200, "{\"access_token\":\"" + nextToken.get()
                        + "\",\"token_type\":\"bearer\",\"expires_in\":300}"));
        MutableClock clock = new MutableClock();
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, clock);

        assertThat(provider.token()).isEqualTo("svc-1");
        nextToken.set("svc-2");
        clock.advanceSeconds(300);

        assertThat(provider.token()).isEqualTo("svc-2");
    }

    @Test
    void usesTheDesignLifetimeWhenExpiresInIsMissing() throws IOException {
        AtomicReference<String> nextToken = new AtomicReference<>("svc-1");
        HttpServer tokenEndpoint = tokenServer(exchange ->
                respond(exchange, 200, "{\"access_token\":\"" + nextToken.get()
                        + "\",\"token_type\":\"bearer\"}"));
        MutableClock clock = new MutableClock();
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, clock);

        assertThat(provider.token()).isEqualTo("svc-1");
        nextToken.set("svc-2");
        clock.advanceSeconds(294);
        assertThat(provider.token()).isEqualTo("svc-1");
        clock.advanceSeconds(2);
        assertThat(provider.token()).isEqualTo("svc-2");
    }

    @Test
    void failedAcquisitionThrowsAndCachesNothing() throws IOException {
        AtomicReference<Integer> status = new AtomicReference<>(500);
        HttpServer tokenEndpoint = tokenServer(exchange -> {
            if (status.get() == 200) {
                respond(exchange, 200, "{\"access_token\":\"svc-1\",\"token_type\":\"bearer\",\"expires_in\":300}");
            } else {
                respond(exchange, status.get(), "{\"error\":\"server_error\"}");
            }
        });
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, new MutableClock());

        assertThatThrownBy(provider::token)
                .isInstanceOf(ServiceTokenException.class)
                .hasMessageContaining("Service token request failed");

        status.set(200);
        assertThat(provider.token()).isEqualTo("svc-1");
    }

    @Test
    void responseWithoutAccessTokenIsRejected() throws IOException {
        HttpServer tokenEndpoint = tokenServer(exchange ->
                respond(exchange, 200, "{\"token_type\":\"bearer\",\"expires_in\":300}"));
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, new MutableClock());

        assertThatThrownBy(provider::token)
                .isInstanceOf(ServiceTokenException.class)
                .hasMessageContaining("no usable bearer token");
    }

    @Test
    void nonBearerTokenTypeIsRejected() throws IOException {
        HttpServer tokenEndpoint = tokenServer(exchange ->
                respond(exchange, 200, "{\"access_token\":\"svc-1\",\"token_type\":\"mac\",\"expires_in\":300}"));
        ClientCredentialsTokenProvider provider = provider(tokenEndpoint, new MutableClock());

        assertThatThrownBy(provider::token)
                .isInstanceOf(ServiceTokenException.class)
                .hasMessageContaining("no usable bearer token");
    }

    @Test
    void missingClientSecretFailsWithoutARequest() throws IOException {
        List<String> bodies = new CopyOnWriteArrayList<>();
        HttpServer tokenEndpoint = tokenServer(exchange -> {
            bodies.add(body(exchange));
            respond(exchange, 200, "{\"access_token\":\"svc-1\",\"token_type\":\"bearer\"}");
        });
        ClientCredentialsTokenProvider provider = new ClientCredentialsTokenProvider(
                RestClient.builder(), tokenUrl(tokenEndpoint), CLIENT_ID, "",
                "operator-service", "operator:invoke", new MutableClock());

        assertThatThrownBy(provider::token)
                .isInstanceOf(ServiceTokenException.class)
                .hasMessageContaining("No client secret");
        assertThat(bodies).isEmpty();
    }

    private ClientCredentialsTokenProvider provider(HttpServer tokenEndpoint, Clock clock) {
        return new ClientCredentialsTokenProvider(
                RestClient.builder(), tokenUrl(tokenEndpoint), CLIENT_ID, CLIENT_CREDENTIAL,
                "operator-service", "operator:invoke", clock);
    }

    private HttpServer tokenServer(Handler handler) throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/token", exchange -> {
            try {
                handler.handle(exchange);
            } finally {
                exchange.close();
            }
        });
        server.start();
        servers.add(server);
        return server;
    }

    private static String tokenUrl(HttpServer server) {
        return "http://localhost:" + server.getAddress().getPort() + "/token";
    }

    private static String body(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void respond(HttpExchange exchange, int status, String payload) throws IOException {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static final class MutableClock extends Clock {

        private Instant now = Instant.parse("2026-12-14T10:00:00Z");

        void advanceSeconds(long seconds) {
            now = now.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @FunctionalInterface
    private interface Handler {
        void handle(HttpExchange exchange) throws IOException;
    }
}
