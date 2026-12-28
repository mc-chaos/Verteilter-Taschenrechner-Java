package io.github.mcchaos.distributedcalculator.backend;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import java.io.StringReader;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.core.JmsTemplate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.server.port=0",
                "spring.datasource.url=jdbc:h2:mem:backend-soap-it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.artemis.mode=embedded",
                "spring.artemis.embedded.enabled=true",
                "spring.artemis.embedded.persistent=false",
                "spring.artemis.embedded.queues=calculator.results",
                "spring.artemis.user=",
                "spring.artemis.password=",
                "spring.jms.template.receive-timeout=300ms"
        })
class SoapCalculationIntegrationTest {

    private static final String LOOPBACK_HOST = InetAddress.getLoopbackAddress().getHostAddress();
    private static final String NAMESPACE = CalculationContract.NAMESPACE;
    private static final String DONE_CORRELATION_ID = "11111111-1111-4111-8111-111111111111";
    private static final String ERROR_CORRELATION_ID = "22222222-2222-4222-8222-222222222222";
    private static final String UNIQUE_CORRELATION_ID = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";

    @LocalServerPort
    private int serverPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JmsTemplate jmsTemplate;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.update("DELETE FROM calculation");
    }

    @Test
    void schemaInitialisesCalculationTableWithExpectedColumns() {
        Map<String, String> columns = jdbcTemplate.query(
                "SELECT COLUMN_NAME, IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_NAME = 'CALCULATION'",
                resultSet -> {
                    Map<String, String> result = new LinkedHashMap<>();
                    while (resultSet.next()) {
                        result.put(resultSet.getString("COLUMN_NAME"), resultSet.getString("IS_NULLABLE"));
                    }
                    return result;
                });

        assertThat(columns).containsKeys(
                "ID", "A", "B", "OPERATOR", "RESULT", "ERROR_CODE", "CREATED_AT",
                "OWNER", "STATUS", "CORRELATION_ID", "RESOLVED_AT");
        assertThat(columns.get("RESULT")).as("result nullable for error rows").isEqualTo("YES");
        assertThat(columns.get("ERROR_CODE")).as("error_code nullable for done rows").isEqualTo("YES");
        assertThat(columns.get("OWNER")).as("owner nullable in the walking skeleton").isEqualTo("YES");
        assertThat(columns.get("CORRELATION_ID")).as("correlation_id not null").isEqualTo("NO");
    }

    @Test
    void correlationIdIsUnique() {
        insertRow(UNIQUE_CORRELATION_ID);

        assertThatThrownBy(() -> insertRow(UNIQUE_CORRELATION_ID))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void validSoapCalculationStoresDoneRowAndPublishesReplyToQueue() throws Exception {
        long before = System.currentTimeMillis();
        HttpResponse<String> response = postSoap(soapEnvelope(
                header(DONE_CORRELATION_ID, null, null), "2", "3", "add"));
        long after = System.currentTimeMillis();

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .doesNotContain(CalculationContract.RESPONSE_ELEMENT)
                .doesNotContain("Fault");

        StoredCalculation row = loadRow(DONE_CORRELATION_ID);
        assertThat(row).isNotNull();
        assertThat(row.id()).isPositive();
        assertThat(row.a()).isEqualTo("2");
        assertThat(row.b()).isEqualTo("3");
        assertThat(row.operator()).isEqualTo("add");
        assertThat(row.result()).isEqualTo("5");
        assertThat(row.errorCode()).isNull();
        assertThat(row.status()).isEqualTo("done");
        assertThat(row.correlationId()).isEqualTo(DONE_CORRELATION_ID);
        assertThat(row.owner()).as("owner is null without M4 authentication").isNull();
        assertThat(row.createdAt()).isNotNull();
        assertThat(row.resolvedAt()).isNotNull();

        Message reply = receiveReply(DONE_CORRELATION_ID);
        assertThat(reply).as("JMS reply for %s", DONE_CORRELATION_ID).isNotNull();
        assertThat(reply).isInstanceOf(TextMessage.class);
        TextMessage textMessage = (TextMessage) reply;
        assertThat(textMessage.getJMSCorrelationID()).isEqualTo(DONE_CORRELATION_ID);
        assertThat(textMessage.getBooleanProperty("error")).isFalse();
        assertReplyHasFourSecondTtl(textMessage, before, after);

        Element root = parseXml(textMessage.getText()).getDocumentElement();
        assertThat(root.getNamespaceURI()).isEqualTo(NAMESPACE);
        assertThat(root.getLocalName()).isEqualTo(CalculationContract.RESPONSE_ELEMENT);
        Map<String, String> fields = childTexts(root);
        assertThat(fields).containsOnlyKeys("result");
        assertThat(fields.get("result")).isEqualTo("5");
    }

    @Test
    void businessErrorPublishesErrorReplyAndStoresErrorRowWithoutResult() throws Exception {
        long before = System.currentTimeMillis();
        HttpResponse<String> response = postSoap(soapEnvelope(
                header(ERROR_CORRELATION_ID, null, null), "abc", "3", "add"));
        long after = System.currentTimeMillis();

        assertThat(response.statusCode()).as("business errors are not SOAP faults").isEqualTo(200);
        assertThat(response.body())
                .doesNotContain(CalculationContract.RESPONSE_ELEMENT)
                .doesNotContain("Fault");

        StoredCalculation row = loadRow(ERROR_CORRELATION_ID);
        assertThat(row).isNotNull();
        assertThat(row.a()).isEqualTo("abc");
        assertThat(row.b()).isEqualTo("3");
        assertThat(row.operator()).isEqualTo("add");
        assertThat(row.result()).as("error rows store no result text").isNull();
        assertThat(row.errorCode()).isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
        assertThat(row.status()).isEqualTo("error");
        assertThat(row.correlationId()).isEqualTo(ERROR_CORRELATION_ID);
        assertThat(row.owner()).isNull();
        assertThat(row.resolvedAt()).isNotNull();

        Message reply = receiveReply(ERROR_CORRELATION_ID);
        assertThat(reply).as("JMS error reply for %s", ERROR_CORRELATION_ID).isNotNull();
        assertThat(reply).isInstanceOf(TextMessage.class);
        TextMessage textMessage = (TextMessage) reply;
        assertThat(textMessage.getJMSCorrelationID()).isEqualTo(ERROR_CORRELATION_ID);
        assertThat(textMessage.getBooleanProperty("error")).isTrue();
        assertReplyHasFourSecondTtl(textMessage, before, after);

        Element root = parseXml(textMessage.getText()).getDocumentElement();
        assertThat(root.getNamespaceURI()).isEqualTo(NAMESPACE);
        assertThat(root.getLocalName()).isEqualTo(CalculationContract.RESPONSE_ELEMENT);
        Map<String, String> fields = childTexts(root);
        assertThat(fields).containsOnlyKeys("errorCode");
        assertThat(fields.get("errorCode")).isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);
    }

    @Test
    void missingCorrelationHeaderProducesGenericSoapFaultWithoutWrites() throws Exception {
        HttpResponse<String> response = postSoap(soapEnvelope("", "2", "3", "add"));

        assertClientSoapFaultWithoutWrites(response);
    }

    @Test
    void blankCorrelationHeaderProducesGenericSoapFaultWithoutWrites() throws Exception {
        HttpResponse<String> response = postSoap(soapEnvelope(
                "<cal:correlationId>   </cal:correlationId>", "2", "3", "add"));

        assertClientSoapFaultWithoutWrites(response);
    }

    @Test
    void unexpectedEndpointExceptionProducesGenericServerSoapFaultWithoutInternals() throws Exception {
        insertRow(UNIQUE_CORRELATION_ID);

        HttpResponse<String> response = postSoap(soapEnvelope(
                header(UNIQUE_CORRELATION_ID, null, null), "2", "3", "add"));

        assertGenericSoapFault(response, "Server");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM calculation", Integer.class))
                .as("the failed insert must not add another row")
                .isEqualTo(1);
        assertThat(jmsTemplate.receiveSelected(
                CalculationContract.REPLY_QUEUE,
                "JMSCorrelationID = '" + UNIQUE_CORRELATION_ID + "'"))
                .as("no reply message for an unexpected server fault")
                .isNull();
    }

    private void assertClientSoapFaultWithoutWrites(HttpResponse<String> response) throws Exception {
        assertGenericSoapFault(response, "Client");

        Integer rows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM calculation", Integer.class);
        assertThat(rows).as("no database row for a protocol-level SOAP error").isZero();
        assertThat(jmsTemplate.receive(CalculationContract.REPLY_QUEUE))
                .as("no reply message for a protocol-level SOAP error")
                .isNull();
    }

    private static void assertGenericSoapFault(HttpResponse<String> response, String expectedFaultCode)
            throws Exception {
        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.body())
                .contains("Fault")
                .doesNotContain("Exception")
                .doesNotContain("java.")
                .doesNotContain("io.github.mcchaos")
                .doesNotContain(".java:")
                .doesNotContain("/home/");

        Document faultDocument = parseXml(response.body());
        assertThat(faultDocument.getElementsByTagNameNS("*", "Fault").getLength())
                .as("SOAP Fault element in the response")
                .isEqualTo(1);
        assertThat(faultDocument.getElementsByTagNameNS("*", "Fault").item(0).getTextContent())
                .as("generic fault reason")
                .isNotBlank();

        var faultCodes = faultDocument.getElementsByTagNameNS("*", "faultcode");
        assertThat(faultCodes.getLength())
                .as("SOAP 1.1 faultcode element in the response")
                .isEqualTo(1);
        assertThat(faultCodes.item(0).getTextContent())
                .as("SOAP 1.1 faultcode must be %s", expectedFaultCode)
                .contains(expectedFaultCode);
    }

    private void insertRow(String correlationId) {
        jdbcTemplate.update(
                "INSERT INTO calculation "
                        + "(a, b, operator, result, error_code, created_at, owner, status, correlation_id, resolved_at) "
                        + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?, ?, ?, CURRENT_TIMESTAMP)",
                "2", "3", "add", "5", null, null, "done", correlationId);
    }

    private StoredCalculation loadRow(String correlationId) {
        return jdbcTemplate.queryForObject(
                "SELECT id, a, b, operator, result, error_code, status, correlation_id, owner, "
                        + "created_at, resolved_at FROM calculation WHERE correlation_id = ?",
                (resultSet, rowNum) -> new StoredCalculation(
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
    }

    private Message receiveReply(String correlationId) {
        return jmsTemplate.receiveSelected(
                CalculationContract.REPLY_QUEUE,
                "JMSCorrelationID = '" + correlationId + "'");
    }

    private void assertReplyHasFourSecondTtl(Message reply, long before, long after) throws Exception {
        long expiration = reply.getJMSExpiration();
        assertThat(expiration).as("reply must carry a JMS expiration").isNotZero();
        long earliest = before + 4000L - 250L;
        long latest = after + 4000L + 250L;
        assertThat(expiration)
                .as("JMS expiration within the 4 s reply TTL window [%d, %d]", earliest, latest)
                .isBetween(earliest, latest);
    }

    private HttpResponse<String> postSoap(String soapXml) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://" + LOOPBACK_HOST + ":" + serverPort + "/ws"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "text/xml; charset=UTF-8")
                .header("SOAPAction", "")
                .POST(HttpRequest.BodyPublishers.ofString(soapXml))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String header(String correlationId, String traceparent, String tracestate) {
        StringBuilder header = new StringBuilder();
        if (correlationId != null) {
            header.append("<cal:correlationId>").append(correlationId).append("</cal:correlationId>");
        }
        if (traceparent != null) {
            header.append("<cal:traceparent>").append(traceparent).append("</cal:traceparent>");
        }
        if (tracestate != null) {
            header.append("<cal:tracestate>").append(tracestate).append("</cal:tracestate>");
        }
        return header.toString();
    }

    private static String soapEnvelope(String headerContent, String a, String b, String operator) {
        return """
                <env:Envelope xmlns:env="http://schemas.xmlsoap.org/soap/envelope/"
                              xmlns:cal="urn:mcchaos:calculator">
                  <env:Header>%s</env:Header>
                  <env:Body>
                    <cal:calculationRequest>
                      <cal:a>%s</cal:a>
                      <cal:b>%s</cal:b>
                      <cal:operator>%s</cal:operator>
                    </cal:calculationRequest>
                  </env:Body>
                </env:Envelope>
                """.formatted(headerContent, a, b, operator);
    }

    private static Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private static Map<String, String> childTexts(Element root) {
        Map<String, String> texts = new LinkedHashMap<>();
        for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && NAMESPACE.equals(element.getNamespaceURI())) {
                texts.put(element.getLocalName(), element.getTextContent());
            }
        }
        return texts;
    }

    private record StoredCalculation(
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
