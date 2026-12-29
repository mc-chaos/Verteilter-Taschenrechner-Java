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
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = FrontendApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.server.port=0",
                "management.health.jms.enabled=false",
                "spring.datasource.url=jdbc:h2:mem:frontend-short-timeout-it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.sql.init.mode=always",
                "spring.artemis.mode=embedded",
                "spring.artemis.embedded.enabled=true",
                "spring.artemis.embedded.persistent=false",
                "spring.artemis.embedded.queues=calculator.results",
                "spring.artemis.user=",
                "spring.artemis.password=",
                "calculator.reply-timeout=300ms"
        })
class CalculationShortTimeoutIntegrationTest {

    private static final FakeSoapBackend BACKEND = new FakeSoapBackend();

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

    @Test
    void shortTimeoutOverridePersistsTimeoutRowAndLateReplyDoesNotChangeIt() throws Exception {
        BACKEND.setResponder(request -> FakeSoapBackend.Response.ok());

        long started = System.nanoTime();
        HttpResponse<String> response = postJson(TestHttp.jsonBody("2", "3", "add"));
        assertThat(response.statusCode()).isEqualTo(202);
        String correlationId = correlationId(response);
        assertThat(BACKEND.awaitRequest(Duration.ofSeconds(2))).isNotNull();

        Map<String, Object> result = awaitResult(correlationId, "timeout", Duration.ofSeconds(3));
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        assertThat(elapsedMillis)
                .as("configured short reply timeout must fire well before the 4 s default")
                .isGreaterThanOrEqualTo(200L)
                .isLessThan(2500L);
        assertThat(result).containsOnlyKeys("status", "result", "errorCode");
        assertThat(result.get("status")).isEqualTo("timeout");
        assertThat(result.get("result")).isNull();
        assertThat(result.get("errorCode")).isEqualTo("TIMEOUT");

        StoredRow stored = loadStoredRow(correlationId);
        assertThat(stored.a()).isEqualTo("2");
        assertThat(stored.b()).isEqualTo("3");
        assertThat(stored.operator()).isEqualTo("add");
        assertThat(stored.result()).isNull();
        assertThat(stored.errorCode()).isEqualTo("TIMEOUT");
        assertThat(stored.status()).isEqualTo("timeout");
        assertThat(stored.correlationId()).isEqualTo(correlationId);
        assertThat(stored.owner()).isNull();
        assertThat(stored.createdAt()).isNotNull();
        assertThat(stored.resolvedAt()).isNotNull();

        JmsReplies.publishResult(jmsTemplate, correlationId, "5", 5000);
        Thread.sleep(400);

        HttpResponse<String> afterLateReply = get("/api/results/" + correlationId);
        assertThat(afterLateReply.statusCode()).isEqualTo(200);
        Map<String, Object> lateResult = ApiAssertions.readObject(afterLateReply.body());
        assertThat(lateResult).containsOnlyKeys("status", "result", "errorCode");
        assertThat(lateResult.get("status")).isEqualTo("timeout");
        assertThat(lateResult.get("result")).isNull();
        assertThat(lateResult.get("errorCode")).isEqualTo("TIMEOUT");

        StoredRow storedAfterLateReply = loadStoredRow(correlationId);
        assertThat(storedAfterLateReply.status()).isEqualTo("timeout");
        assertThat(storedAfterLateReply.result()).isNull();
        assertThat(storedAfterLateReply.errorCode()).isEqualTo("TIMEOUT");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"soap:Client", "soap:Server"})
    void soapFaultOnBackendReturns503AndCleansUpPending(String faultCode) throws Exception {
        BACKEND.setResponder(request ->
                FakeSoapBackend.Response.status(500, faultXml(faultCode)));

        HttpResponse<String> response = postJson(TestHttp.jsonBody("2", "3", "add"));

        ApiAssertions.assertGenericError(response, 503, "SERVICE_UNAVAILABLE");
        assertThat(response.body()).doesNotContain("Fault");

        FakeSoapBackend.RecordedRequest soapRequest = BACKEND.awaitRequest(Duration.ofSeconds(2));
        assertThat(soapRequest).as("SOAP request reached the failing backend").isNotNull();
        Document soapDocument = SoapXml.parse(soapRequest.body());
        String correlationId = SoapXml.headerText(soapDocument, CalculationContract.CORRELATION_HEADER);
        assertThat(correlationId).isNotBlank();

        ApiAssertions.assertGenericError(
                get("/api/results/" + correlationId), 404, "NOT_FOUND");
        assertThat(rowCount()).as("no timeout row for a failed SOAP send").isZero();

        Thread.sleep(500);

        ApiAssertions.assertGenericError(
                get("/api/results/" + correlationId), 404, "NOT_FOUND");
        assertThat(rowCount()).as("pending must not later turn into a timeout row").isZero();
        assertThat(probe.receive(CalculationContract.REPLY_QUEUE))
                .as("no reply was created for a failed SOAP send")
                .isNull();
    }

    private String correlationId(HttpResponse<String> response) {
        Map<String, Object> body = ApiAssertions.readObject(response.body());
        assertThat(body).containsOnlyKeys("correlationId");
        assertThat(body.get("correlationId")).isInstanceOf(String.class);
        return (String) body.get("correlationId");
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

    private StoredRow loadStoredRow(String correlationId) {
        List<StoredRow> rows = jdbcTemplate.query(
                "SELECT id, a, b, operator, result, error_code, status, correlation_id, owner, "
                        + "created_at, resolved_at FROM calculation WHERE correlation_id = ?",
                (resultSet, rowNum) -> new StoredRow(
                        resultSet.getLong("id"),
                        resultSet.getString("a"),
                        resultSet.getString("b"),
                        resultSet.getString("operator"),
                        resultSet.getString("result"),
                        resultSet.getString("error_code"),
                        resultSet.getString("status"),
                        resultSet.getString("correlation_id"),
                        resultSet.getString("owner"),
                        resultSet.getTimestamp("created_at"),
                        resultSet.getTimestamp("resolved_at")),
                correlationId);
        assertThat(rows).as("stored row for %s", correlationId).hasSize(1);
        return rows.get(0);
    }

    private int rowCount() {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM calculation", Integer.class);
        return count == null ? 0 : count;
    }

    private void recreateSchema() {
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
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

    private static String faultXml(String faultCode) {
        return "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body><soap:Fault><faultcode>" + faultCode + "</faultcode>"
                + "<faultstring>Generic fault</faultstring></soap:Fault></soap:Body>"
                + "</soap:Envelope>";
    }

    private record StoredRow(
            long id,
            String a,
            String b,
            String operator,
            String result,
            String errorCode,
            String status,
            String correlationId,
            String owner,
            Timestamp createdAt,
            Timestamp resolvedAt) {
    }
}
