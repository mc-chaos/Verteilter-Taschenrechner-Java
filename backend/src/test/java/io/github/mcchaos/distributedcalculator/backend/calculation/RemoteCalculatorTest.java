package io.github.mcchaos.distributedcalculator.backend.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.ssl.SslBundle;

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
    void unparseableErrorAnswerBecomesServiceUnavailable() throws IOException {
        HttpServer server = server(exchange -> respond(exchange, 400, "not json"));
        RemoteCalculator calculator = new RemoteCalculator(Map.of("add", baseUrl(server)), TIMEOUT);

        assertThatThrownBy(() -> calculator.evaluate("2", "3", "add"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("SERVICE_UNAVAILABLE");
    }

    @ParameterizedTest(name = "{0}: {1}, {2}, {3}")
    @CsvSource({
            "INVALID_OPERAND, abc, 7, mul",
            "DIVISION_BY_ZERO, 7, 0, div"
    })
    void businessErrorKeepsItsCodeLikeTheLocalPath(String code, String a, String b, String operator)
            throws IOException {
        HttpServer server = server(exchange ->
                respond(exchange, 400, "{\"result\":null,\"errorCode\":\"" + code + "\"}"));
        RemoteCalculator remote = new RemoteCalculator(Map.of(operator, baseUrl(server)), TIMEOUT);
        LocalCalculator local = new LocalCalculator(new CalculationService());

        assertThatThrownBy(() -> local.evaluate(a, b, operator))
                .isInstanceOf(CalculationException.class)
                .hasMessage(code);
        assertThatThrownBy(() -> remote.evaluate(a, b, operator))
                .isInstanceOf(CalculationException.class)
                .hasMessage(code);
    }

    @Test
    void operandTooLongKeepsItsCodeLikeTheLocalPath() throws IOException {
        String overlong = "1".repeat(101);
        HttpServer server = server(exchange ->
                respond(exchange, 400, "{\"result\":null,\"errorCode\":\"OPERAND_TOO_LONG\"}"));
        RemoteCalculator remote = new RemoteCalculator(Map.of("mul", baseUrl(server)), TIMEOUT);
        LocalCalculator local = new LocalCalculator(new CalculationService());

        assertThatThrownBy(() -> local.evaluate(overlong, "7", "mul"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("OPERAND_TOO_LONG");
        assertThatThrownBy(() -> remote.evaluate(overlong, "7", "mul"))
                .isInstanceOf(CalculationException.class)
                .hasMessage("OPERAND_TOO_LONG");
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

    @Test
    void bundleWithPlainHttpOperatorFailsAtStartup() {
        assertThatThrownBy(() -> new RemoteCalculator(
                Map.of("add", "http://localhost:8080"), TIMEOUT, null, mock(SslBundle.class)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("add")
                .hasMessageContaining("non-HTTPS");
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
