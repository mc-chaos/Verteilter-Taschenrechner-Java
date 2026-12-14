package io.github.mcchaos.distributedcalculator.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RemoteCalculatorServiceTokenTest {

    private static final Duration TIMEOUT = Duration.ofMillis(250);

    private final List<HttpServer> servers = new CopyOnWriteArrayList<>();

    @AfterEach
    void stopServers() {
        servers.forEach(server -> server.stop(0));
    }

    @Test
    void attachesTheServiceTokenAsBearerToEveryOperatorCall() throws IOException {
        List<String> authorizations = new CopyOnWriteArrayList<>();
        HttpServer operator = operatorServer(exchange -> {
            authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, "{\"result\":\"5\",\"errorCode\":null}");
        });
        RemoteCalculator calculator = new RemoteCalculator(
                Map.of("add", baseUrl(operator)), TIMEOUT, () -> "svc-token");

        assertThat(calculator.evaluate("2", "3", "add").result()).isEqualTo("5");
        assertThat(calculator.evaluate("2", "3", "add").result()).isEqualTo("5");
        assertThat(authorizations).containsExactly("Bearer svc-token", "Bearer svc-token");
    }

    @Test
    void failedTokenAcquisitionFailsTheCallWithoutSendingARequest() throws IOException {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer operator = operatorServer(exchange -> {
            requests.add(body(exchange));
            respond(exchange, 200, "{\"result\":\"5\",\"errorCode\":null}");
        });
        ServiceTokenProvider failing = () -> {
            throw new ServiceTokenException("no token");
        };
        RemoteCalculator calculator = new RemoteCalculator(
                Map.of("add", baseUrl(operator)), TIMEOUT, failing);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
        assertThat(requests).isEmpty();
    }

    @Test
    void blankTokenFailsTheCallWithoutSendingARequest() throws IOException {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer operator = operatorServer(exchange -> {
            requests.add(body(exchange));
            respond(exchange, 200, "{\"result\":\"5\",\"errorCode\":null}");
        });
        RemoteCalculator calculator = new RemoteCalculator(
                Map.of("add", baseUrl(operator)), TIMEOUT, () -> " ");

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
        assertThat(requests).isEmpty();
    }

    private HttpServer operatorServer(Handler handler) throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/calculate", exchange -> {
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

    private static String baseUrl(HttpServer server) {
        return "http://localhost:" + server.getAddress().getPort();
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

    @FunctionalInterface
    private interface Handler {
        void handle(HttpExchange exchange) throws IOException;
    }
}
