package io.github.mcchaos.distributedcalculator.frontend.api;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.FrontendApplication;
import io.github.mcchaos.distributedcalculator.frontend.support.ApiAssertions;
import io.github.mcchaos.distributedcalculator.frontend.support.FakeSoapBackend;
import io.github.mcchaos.distributedcalculator.frontend.support.JmsProbe;
import io.github.mcchaos.distributedcalculator.frontend.support.JmsReplies;
import io.github.mcchaos.distributedcalculator.frontend.support.SoapXml;
import io.github.mcchaos.distributedcalculator.frontend.support.TestHttp;
import jakarta.jms.ConnectionFactory;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = FrontendApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.server.port=0",
                "management.health.jms.enabled=false",
                "spring.datasource.url=jdbc:h2:mem:frontend-api-it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.sql.init.mode=always",
                "spring.artemis.mode=embedded",
                "spring.artemis.embedded.enabled=true",
                "spring.artemis.embedded.persistent=false",
                "spring.artemis.embedded.queues=calculator.results",
                "spring.artemis.user=",
                "spring.artemis.password="
        })
class CalculationApiIntegrationTest {

    private static final String NAMESPACE = CalculationContract.NAMESPACE;
    private static final FakeSoapBackend BACKEND = new FakeSoapBackend();
    private static final String UNKNOWN_CORRELATION_ID = "99999999-9999-4999-8999-999999999999";
    private static final String STORED_DONE_ID = "11111111-1111-4111-8111-111111111111";
    private static final String STORED_ERROR_ID = "22222222-2222-4222-8222-222222222222";
    private static final String STORED_TIMEOUT_RECENT_ID = "33333333-3333-4333-8333-333333333333";
    private static final String STORED_TIMEOUT_OLD_ID = "44444444-4444-4444-8444-444444444444";
    private static final String UUID_PATTERN =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    @DynamicPropertySource
    static void backendProperties(DynamicPropertyRegistry registry) {
        registry.add("calculator.backend.uri", BACKEND::baseUri);
    }

    @LocalServerPort
    private int serverPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JmsTemplate jmsTemplate;

    @Autowired
    private ConnectionFactory connectionFactory;

    private JmsProbe probe;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeEach
    void setUp() {
        BACKEND.reset();
        probe = new JmsProbe(connectionFactory);
        probe.purge(CalculationContract.REPLY_QUEUE);
        recreateSchema();
        jdbcTemplate.update("DELETE FROM calculation");
    }

    @AfterEach
    void noFakeBackendHandlerFailure() {
        assertThat(BACKEND.handlerFailure()).as("fake SOAP backend handler failed").isNull();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void invalidInputReturns400WithGenericErrorAndNoSideEffects(
            String description, String body, String expectedCode) throws Exception {
        HttpResponse<String> response = postJson(body);

        Map<String, Object> error = ApiAssertions.assertGenericError(response, 400, expectedCode);
        assertThat(error.get("message")).as("message for %s", description).isNotNull();
        assertThat(BACKEND.requestCount()).as("no SOAP request for %s", description).isZero();
        assertThat(rowCount()).as("no H2 row for %s", description).isZero();
        assertThat(probe.receive(CalculationContract.REPLY_QUEUE))
                .as("no JMS message for %s", description)
                .isNull();
    }

    @Test
    void validPostReturns202WithUuidAndSendsOneWaySoapRequestWithCorrelationHeader() throws Exception {
        BACKEND.setResponder(request -> {
            Document document = SoapXml.parse(request.body());
            String correlationId = SoapXml.headerText(document, CalculationContract.CORRELATION_HEADER);
            JmsReplies.publishResult(jmsTemplate, correlationId, "5", 5000);
            return FakeSoapBackend.Response.ok();
        });

        HttpResponse<String> response = postJson(TestHttp.jsonBody("2", "3", "add"));

        assertThat(response.statusCode()).isEqualTo(202);
        ApiAssertions.assertNoInternals(response.body());
        Map<String, Object> postBody = ApiAssertions.readObject(response.body());
        assertThat(postBody).containsOnlyKeys("correlationId");
        assertThat(postBody.get("correlationId")).isInstanceOf(String.class);
        String correlationId = (String) postBody.get("correlationId");
        assertThat(correlationId).matches(UUID_PATTERN);
        UUID.fromString(correlationId);

        FakeSoapBackend.RecordedRequest soapRequest = BACKEND.awaitRequest(Duration.ofSeconds(2));
        assertThat(soapRequest).as("one-way SOAP request reached the backend").isNotNull();
        assertThat(soapRequest.method()).isEqualTo("POST");
        assertThat(soapRequest.path()).isEqualTo("/ws");
        assertSoapContentType(soapRequest.contentType());
        assertThat(soapRequest.soapAction() == null || soapRequest.soapAction().isEmpty())
                .as("SOAPAction must be empty, was '%s'", soapRequest.soapAction())
                .isTrue();

        Document soapDocument = SoapXml.parse(soapRequest.body());
        assertThat(SoapXml.headerText(soapDocument, CalculationContract.CORRELATION_HEADER))
                .as("SOAP header correlationId")
                .isEqualTo(correlationId);
        Element calculation = SoapXml.bodyElement(
                soapDocument, NAMESPACE, CalculationContract.REQUEST_ELEMENT);
        assertThat(calculation).as("SOAP body calculationRequest").isNotNull();
        Map<String, String> fields = SoapXml.childTexts(calculation, NAMESPACE);
        assertThat(fields).containsOnlyKeys("a", "b", "operator");
        assertThat(fields.get("a")).isEqualTo("2");
        assertThat(fields.get("b")).isEqualTo("3");
        assertThat(fields.get("operator")).isEqualTo("add");

        Map<String, Object> result = awaitResult(correlationId, "done", Duration.ofSeconds(3));
        assertThat(result).containsOnlyKeys("status", "result", "errorCode");
        assertThat(result.get("status")).isEqualTo("done");
        assertThat(result.get("result")).isEqualTo("5");
        assertThat(result.get("errorCode")).isNull();
    }

    @Test
    void errorReplyFromJmsYieldsErrorStatusWithGenericCodeAndNullResult() throws Exception {
        BACKEND.setResponder(request -> {
            Document document = SoapXml.parse(request.body());
            String correlationId = SoapXml.headerText(document, CalculationContract.CORRELATION_HEADER);
            JmsReplies.publishError(
                    jmsTemplate, correlationId, CalculationContract.ERROR_INVALID_OPERAND, 5000);
            return FakeSoapBackend.Response.ok();
        });

        HttpResponse<String> response = postJson(TestHttp.jsonBody("2", "3", "add"));

        assertThat(response.statusCode()).isEqualTo(202);
        String correlationId = correlationId(response);
        assertThat(BACKEND.awaitRequest(Duration.ofSeconds(2))).isNotNull();

        Map<String, Object> result = awaitResult(correlationId, "error", Duration.ofSeconds(3));
        assertThat(result).containsOnlyKeys("status", "result", "errorCode");
        assertThat(result.get("status")).isEqualTo("error");
        assertThat(result.get("result")).isNull();
        assertThat(result.get("errorCode")).isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
    }

    @Test
    void pendingCalculationAnswers202UntilReplyArrives() throws Exception {
        BACKEND.setResponder(request -> FakeSoapBackend.Response.ok());

        HttpResponse<String> response = postJson(TestHttp.jsonBody("2", "3", "add"));

        assertThat(response.statusCode()).isEqualTo(202);
        String correlationId = correlationId(response);

        HttpResponse<String> pending = get("/api/results/" + correlationId);
        assertThat(pending.statusCode()).isEqualTo(202);
        Map<String, Object> pendingBody = ApiAssertions.readObject(pending.body());
        assertThat(pendingBody).containsOnlyKeys("status").containsEntry("status", "pending");

        assertThat(BACKEND.awaitRequest(Duration.ofSeconds(2))).isNotNull();
        JmsReplies.publishResult(jmsTemplate, correlationId, "5", 5000);

        Map<String, Object> result = awaitResult(correlationId, "done", Duration.ofSeconds(3));
        assertThat(result.get("result")).isEqualTo("5");
        assertThat(result.get("errorCode")).isNull();
    }

    @Test
    void hundredDigitOperandsAreAccepted() throws Exception {
        BACKEND.setResponder(request -> {
            Document document = SoapXml.parse(request.body());
            String correlationId = SoapXml.headerText(document, CalculationContract.CORRELATION_HEADER);
            JmsReplies.publishResult(jmsTemplate, correlationId, "5", 5000);
            return FakeSoapBackend.Response.ok();
        });
        String positiveHundred = "9".repeat(100);
        String negativeHundred = "-" + "1" + "0".repeat(99);

        acceptAndResolve(positiveHundred, "2", "add");
        acceptAndResolve("2", negativeHundred, "mul");
    }

    @Test
    void unknownCorrelationIdReturns404WithErrorObject() throws Exception {
        HttpResponse<String> response = get("/api/results/" + UNKNOWN_CORRELATION_ID);

        ApiAssertions.assertGenericError(response, 404, "NOT_FOUND");
    }

    @Test
    void storedRowsAreReadForDoneErrorRecentTimeoutAndOldTimeoutReturns404() throws Exception {
        Instant now = Instant.now();
        Timestamp recent = Timestamp.from(now);
        Timestamp recentTimeout = Timestamp.from(now.minusSeconds(30));
        Timestamp oldTimeout = Timestamp.from(now.minusSeconds(61));
        insertRow("7", "2", "sub", "5", null, "done", STORED_DONE_ID, null, recent, recent);
        insertRow("2", "3", "add", null, CalculationContract.ERROR_INVALID_OPERAND,
                "error", STORED_ERROR_ID, null, recent, recent);
        insertRow("4", "5", "add", null, "TIMEOUT", "timeout",
                STORED_TIMEOUT_RECENT_ID, null, recentTimeout, recentTimeout);
        insertRow("6", "7", "add", null, "TIMEOUT", "timeout",
                STORED_TIMEOUT_OLD_ID, null, oldTimeout, oldTimeout);

        HttpResponse<String> doneResponse = get("/api/results/" + STORED_DONE_ID);
        assertThat(doneResponse.statusCode()).isEqualTo(200);
        Map<String, Object> done = ApiAssertions.readObject(doneResponse.body());
        assertThat(done).containsOnlyKeys("status", "result", "errorCode");
        assertThat(done.get("status")).isEqualTo("done");
        assertThat(done.get("result")).isEqualTo("5");
        assertThat(done.get("errorCode")).isNull();

        HttpResponse<String> errorResponse = get("/api/results/" + STORED_ERROR_ID);
        assertThat(errorResponse.statusCode()).isEqualTo(200);
        Map<String, Object> error = ApiAssertions.readObject(errorResponse.body());
        assertThat(error).containsOnlyKeys("status", "result", "errorCode");
        assertThat(error.get("status")).isEqualTo("error");
        assertThat(error.get("result")).isNull();
        assertThat(error.get("errorCode")).isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);

        HttpResponse<String> recentTimeoutResponse = get("/api/results/" + STORED_TIMEOUT_RECENT_ID);
        assertThat(recentTimeoutResponse.statusCode()).isEqualTo(200);
        Map<String, Object> recentTimeoutBody = ApiAssertions.readObject(recentTimeoutResponse.body());
        assertThat(recentTimeoutBody).containsOnlyKeys("status", "result", "errorCode");
        assertThat(recentTimeoutBody.get("status")).isEqualTo("timeout");
        assertThat(recentTimeoutBody.get("result")).isNull();
        assertThat(recentTimeoutBody.get("errorCode")).isEqualTo("TIMEOUT");

        HttpResponse<String> oldTimeoutResponse = get("/api/results/" + STORED_TIMEOUT_OLD_ID);
        ApiAssertions.assertGenericError(oldTimeoutResponse, 404, "NOT_FOUND");
    }

    @Test
    void historyReturnsNewestTenRowsWithAllFields() throws Exception {
        Timestamp now = Timestamp.from(Instant.now());
        for (int i = 1; i <= 12; i++) {
            boolean newest = i == 12;
            insertRow(
                    String.valueOf(i),
                    "1",
                    "add",
                    newest ? null : String.valueOf(i + 1),
                    newest ? CalculationContract.ERROR_INVALID_OPERAND : null,
                    newest ? "error" : "done",
                    String.format("history-%02d", i),
                    null,
                    now,
                    now);
        }

        HttpResponse<String> response = get("/api/history");

        assertThat(response.statusCode()).isEqualTo(200);
        ApiAssertions.assertNoInternals(response.body());
        List<Map<String, Object>> rows = ApiAssertions.readList(response.body());
        assertThat(rows).hasSize(10);
        for (int i = 0; i < rows.size(); i++) {
            Map<String, Object> row = rows.get(i);
            assertThat(row).containsOnlyKeys(
                    "id", "a", "b", "operator", "result", "status", "correlationId", "owner");
            assertThat(row.get("owner")).isNull();
            assertThat(row.get("id")).isInstanceOf(Number.class);
            if (i > 0) {
                long previousId = ((Number) rows.get(i - 1).get("id")).longValue();
                long currentId = ((Number) row.get("id")).longValue();
                assertThat(previousId).as("history ordered by id DESC").isGreaterThan(currentId);
            }
        }

        Map<String, Object> newestRow = rows.get(0);
        assertThat(newestRow.get("correlationId")).isEqualTo("history-12");
        assertThat(newestRow.get("a")).isEqualTo("12");
        assertThat(newestRow.get("b")).isEqualTo("1");
        assertThat(newestRow.get("operator")).isEqualTo("add");
        assertThat(newestRow.get("result")).isNull();
        assertThat(newestRow.get("status")).isEqualTo("error");
        assertThat(rows.get(9).get("correlationId")).isEqualTo("history-03");
        assertThat(rows.get(9).get("result")).isEqualTo("4");
    }

    @Test
    void emptyHistoryReturnsEmptyArray() throws Exception {
        HttpResponse<String> response = get("/api/history");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(ApiAssertions.readList(response.body())).isEmpty();
    }

    @Test
    void databaseOutageReturnsGeneric503ForResultsAndHistory() throws Exception {
        jdbcTemplate.execute("DROP TABLE calculation");
        try {
            HttpResponse<String> resultsResponse = get("/api/results/" + UNKNOWN_CORRELATION_ID);
            ApiAssertions.assertGenericError(resultsResponse, 503, null);

            HttpResponse<String> historyResponse = get("/api/history");
            ApiAssertions.assertGenericError(historyResponse, 503, null);
        } finally {
            recreateSchema();
        }
    }

    private void acceptAndResolve(String a, String b, String operator) throws Exception {
        HttpResponse<String> response = postJson(TestHttp.jsonBody(a, b, operator));
        assertThat(response.statusCode()).as("POST for %s %s %s", a, operator, b).isEqualTo(202);
        String correlationId = correlationId(response);
        assertThat(BACKEND.awaitRequest(Duration.ofSeconds(2))).isNotNull();
        Map<String, Object> result = awaitResult(correlationId, "done", Duration.ofSeconds(3));
        assertThat(result.get("result")).isEqualTo("5");
    }

    private static Stream<Arguments> invalidRequests() {
        String overlong = "1" + "0".repeat(100);
        return Stream.of(
                Arguments.of("malformed JSON", "{", "INVALID_REQUEST"),
                Arguments.of("empty body", "", "INVALID_REQUEST"),
                Arguments.of("JSON array", "[]", "INVALID_REQUEST"),
                Arguments.of("missing a", "{\"b\":\"3\",\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("missing b", "{\"a\":\"2\",\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("missing operator", "{\"a\":\"2\",\"b\":\"3\"}", "INVALID_REQUEST"),
                Arguments.of("numeric a", "{\"a\":2,\"b\":\"3\",\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("numeric b", "{\"a\":\"2\",\"b\":3,\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("boolean a", "{\"a\":true,\"b\":\"3\",\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("boolean b", "{\"a\":\"2\",\"b\":false,\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("null a", "{\"a\":null,\"b\":\"3\",\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("null b", "{\"a\":\"2\",\"b\":null,\"operator\":\"add\"}", "INVALID_REQUEST"),
                Arguments.of("null operator", "{\"a\":\"2\",\"b\":\"3\",\"operator\":null}", "INVALID_REQUEST"),
                Arguments.of("numeric operator", "{\"a\":\"2\",\"b\":\"3\",\"operator\":42}", "INVALID_REQUEST"),
                Arguments.of("non-digit a", TestHttp.jsonBody("abc", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("non-digit b", TestHttp.jsonBody("2", "abc", "add"), "INVALID_OPERAND"),
                Arguments.of("decimal a", TestHttp.jsonBody("2.5", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("plus sign a", TestHttp.jsonBody("+2", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("whitespace a", TestHttp.jsonBody(" 2", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("underscore a", TestHttp.jsonBody("1_000", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("empty a", TestHttp.jsonBody("", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("minus only b", TestHttp.jsonBody("2", "-", "add"), "INVALID_OPERAND"),
                Arguments.of("double minus a", TestHttp.jsonBody("--2", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("zero a", TestHttp.jsonBody("0", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("zero b", TestHttp.jsonBody("2", "0", "add"), "INVALID_OPERAND"),
                Arguments.of("negative zero a", TestHttp.jsonBody("-0", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("negative zero b", TestHttp.jsonBody("2", "-0", "add"), "INVALID_OPERAND"),
                Arguments.of("double zero a", TestHttp.jsonBody("00", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("negative double zero b", TestHttp.jsonBody("2", "-00", "add"), "INVALID_OPERAND"),
                Arguments.of("triple zero a", TestHttp.jsonBody("000", "3", "add"), "INVALID_OPERAND"),
                Arguments.of("a 101 digits", TestHttp.jsonBody(overlong, "2", "add"), "OPERAND_TOO_LONG"),
                Arguments.of("b 101 digits", TestHttp.jsonBody("2", overlong, "add"), "OPERAND_TOO_LONG"),
                Arguments.of("a minus and 101 digits", TestHttp.jsonBody("-" + overlong, "2", "add"), "OPERAND_TOO_LONG"),
                Arguments.of("unknown operator", TestHttp.jsonBody("2", "3", "pow"), "UNKNOWN_OPERATOR"),
                Arguments.of("uppercase operator", TestHttp.jsonBody("2", "3", "ADD"), "UNKNOWN_OPERATOR"),
                Arguments.of("operator with trailing space", TestHttp.jsonBody("2", "3", "add "), "UNKNOWN_OPERATOR"),
                Arguments.of("empty operator", TestHttp.jsonBody("2", "3", ""), "UNKNOWN_OPERATOR"));
    }

    private String correlationId(HttpResponse<String> response) {
        Map<String, Object> body = ApiAssertions.readObject(response.body());
        assertThat(body).containsOnlyKeys("correlationId");
        assertThat(body.get("correlationId")).isInstanceOf(String.class);
        String correlationId = (String) body.get("correlationId");
        assertThat(correlationId).matches(UUID_PATTERN);
        UUID.fromString(correlationId);
        return correlationId;
    }

    private Map<String, Object> awaitResult(String correlationId, String expectedStatus, Duration timeout)
            throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        HttpResponse<String> lastResponse = null;
        while (System.nanoTime() < deadline) {
            lastResponse = get("/api/results/" + correlationId);
            if (lastResponse.statusCode() == 200) {
                Map<String, Object> body = ApiAssertions.readObject(lastResponse.body());
                if (expectedStatus.equals(body.get("status"))) {
                    return body;
                }
            }
            Thread.sleep(25);
        }
        throw new AssertionError("result " + correlationId + " did not reach status "
                + expectedStatus + " within " + timeout + "; last HTTP status="
                + (lastResponse == null ? "none" : lastResponse.statusCode())
                + " body=" + (lastResponse == null ? "" : lastResponse.body()));
    }

    private HttpResponse<String> postJson(String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(TestHttp.uri(serverPort, "/api/calculate"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(TestHttp.uri(serverPort, path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private int rowCount() {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM calculation", Integer.class);
        return count == null ? 0 : count;
    }

    private void insertRow(String a, String b, String operator, String result, String errorCode,
            String status, String correlationId, String owner, Timestamp createdAt, Timestamp resolvedAt) {
        jdbcTemplate.update(
                "INSERT INTO calculation "
                        + "(a, b, operator, result, error_code, created_at, owner, status, "
                        + "correlation_id, resolved_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                a, b, operator, result, errorCode, createdAt, owner, status, correlationId, resolvedAt);
    }

    private void recreateSchema() {
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
    }

    private static void assertSoapContentType(String contentType) {
        assertThat(contentType).as("SOAP Content-Type").isNotNull();
        String normalized = contentType.toLowerCase(Locale.ROOT).replace(" ", "");
        assertThat(normalized).startsWith("text/xml").contains("charset=utf-8");
    }
}
