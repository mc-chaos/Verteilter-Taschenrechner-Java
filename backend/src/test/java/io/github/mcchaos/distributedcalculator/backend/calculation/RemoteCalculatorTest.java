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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RemoteCalculatorTest {

    private static final Duration TIMEOUT = Duration.ofMillis(250);

    private final List<HttpServer> servers = new ArrayList<>();

    @AfterEach
    void stopServers() {
        servers.forEach(server -> server.stop(0));
    }

    @Test
    void dispatchesToTheTargetOfEachOperator() throws IOException {
        List<String> addRequests = new CopyOnWriteArrayList<>();
        List<String> mulRequests = new CopyOnWriteArrayList<>();
        HttpServer add = server(exchange -> {
            addRequests.add(body(exchange));
            respond(exchange, 200, "{\"result\":\"5\",\"errorCode\":null}");
        });
        HttpServer mul = server(exchange -> {
            mulRequests.add(body(exchange));
            respond(exchange, 200, "{\"result\":\"42\",\"errorCode\":null}");
        });

        RemoteCalculator calculator = new RemoteCalculator(
                Map.of("add", baseUrl(add), "mul", baseUrl(mul)), TIMEOUT);

        assertThat(calculator.evaluate("2", "3", "add").result()).isEqualTo("5");
        assertThat(calculator.evaluate("6", "7", "mul").result()).isEqualTo("42");
        assertThat(addRequests).singleElement().asString().contains("\"operator\":\"add\"");
        assertThat(mulRequests).singleElement().asString().contains("\"operator\":\"mul\"");
    }

    @Test
    void unknownOperatorIsRejectedByTheAllowList() throws IOException {
        List<String> requests = new CopyOnWriteArrayList<>();
        HttpServer server = server(exchange -> {
            requests.add(body(exchange));
            respond(exchange, 200, "{\"result\":\"8\",\"errorCode\":null}");
        });

        RemoteCalculator calculator = new RemoteCalculator(
                Map.of("add", baseUrl(server), "pow", baseUrl(server)), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "pow"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("UNKNOWN_OPERATOR");
        assertThat(requests).isEmpty();
    }

    @Test
    void operatorWithoutConfiguredDestinationIsUnknown() {
        RemoteCalculator calculator = new RemoteCalculator(Map.of(), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("UNKNOWN_OPERATOR");
    }

    @Test
    void non2xxAnswerBecomesServiceUnavailable() throws IOException {
        HttpServer server = server(exchange -> respond(exchange, 500, "boom"));
        RemoteCalculator calculator = new RemoteCalculator(Map.of("add", baseUrl(server)), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
    }

    @Test
    void rejectedAnswerBecomesServiceUnavailable() throws IOException {
        HttpServer server = server(exchange ->
                respond(exchange, 400, "{\"result\":null,\"errorCode\":\"INVALID_OPERAND\"}"));
        RemoteCalculator calculator = new RemoteCalculator(Map.of("add", baseUrl(server)), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
    }

    @Test
    void downOperatorBecomesServiceUnavailable() throws IOException {
        HttpServer probe = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        int freePort = probe.getAddress().getPort();
        probe.stop(0);

        RemoteCalculator calculator = new RemoteCalculator(
                Map.of("add", "http://localhost:" + freePort), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
    }

    @Test
    void timeoutBecomesServiceUnavailable() throws IOException {
        HttpServer server = server(exchange -> {
            sleep(2000);
            try {
                respond(exchange, 200, "{\"result\":\"5\",\"errorCode\":null}");
            } catch (IOException ignored) {
                // The client already gave up; the stub may write into a closed exchange.
            }
        });
        RemoteCalculator calculator = new RemoteCalculator(Map.of("add", baseUrl(server)), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
    }

    private HttpServer server(Handler handler) throws IOException {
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

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    @FunctionalInterface
    private interface Handler {
        void handle(HttpExchange exchange) throws IOException;
    }
}
