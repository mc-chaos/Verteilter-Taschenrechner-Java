package io.github.mcchaos.distributedcalculator.frontend;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.support.ApiAssertions;
import io.github.mcchaos.distributedcalculator.frontend.support.FakeSoapBackend;
import io.github.mcchaos.distributedcalculator.frontend.support.SoapXml;
import io.github.mcchaos.distributedcalculator.frontend.support.TestHttp;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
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
                "spring.datasource.url=jdbc:h2:mem:frontend-trace-it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.sql.init.mode=always",
                "spring.artemis.mode=embedded",
                "spring.artemis.embedded.enabled=true",
                "spring.artemis.embedded.persistent=false",
                "spring.artemis.embedded.queues=calculator.results",
                "spring.artemis.user=",
                "spring.artemis.password=",
                "calculator.reply-timeout=10s",
                "management.tracing.enabled=true",
                "management.tracing.sampling.probability=1.0",
                "management.tracing.export.otlp.enabled=false"
        })
@Import(TracePropagationIntegrationTest.TracingCaptureConfiguration.class)
class TracePropagationIntegrationTest {

    private static final FakeSoapBackend BACKEND = new FakeSoapBackend();
    private static final String INCOMING_TRACE_ID = "4bf92f3577b34da6" + "a3ce929d0e0e4736";
    private static final String INCOMING_PARENT_SPAN_ID = "00f067aa0ba902b7";
    private static final String TRACEPARENT =
            "00-" + INCOMING_TRACE_ID + "-" + INCOMING_PARENT_SPAN_ID + "-01";
    private static final String TRACESTATE = "vendor=value";
    private static final String UUID_PATTERN =
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";

    @DynamicPropertySource
    static void backendProperties(DynamicPropertyRegistry registry) {
        registry.add("calculator.backend.uri", BACKEND::baseUri);
    }

    @LocalServerPort
    private int serverPort;

    @Autowired
    private SpanCapture spanCapture;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @AfterEach
    void noFakeBackendHandlerFailure() {
        assertThat(BACKEND.handlerFailure()).as("fake SOAP backend handler failed").isNull();
    }

    @Test
    void continuesIncomingTraceIntoSoapHeadersAndTagsFrontendSpanWithCorrelationId() throws Exception {
        BACKEND.reset();
        BACKEND.setResponder(request -> FakeSoapBackend.Response.ok());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(TestHttp.uri(serverPort, "/api/calculate"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("traceparent", TRACEPARENT)
                .header("tracestate", TRACESTATE)
                .POST(HttpRequest.BodyPublishers.ofString(TestHttp.jsonBody("2", "3", "add")))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(202);
        Map<String, Object> postBody = ApiAssertions.readObject(response.body());
        assertThat(postBody).containsOnlyKeys("correlationId");
        assertThat(postBody.get("correlationId")).isInstanceOf(String.class);
        String correlationId = (String) postBody.get("correlationId");
        assertThat(correlationId).matches(UUID_PATTERN);
        UUID.fromString(correlationId);

        FakeSoapBackend.RecordedRequest soapRequest = BACKEND.awaitRequest(Duration.ofSeconds(2));
        assertThat(soapRequest).as("one-way SOAP request reached the backend").isNotNull();
        Document soapDocument = SoapXml.parse(soapRequest.body());
        String soapTraceparent = SoapXml.headerText(soapDocument, CalculationContract.TRACEPARENT_HEADER);
        String soapTracestate = SoapXml.headerText(soapDocument, CalculationContract.TRACESTATE_HEADER);
        assertThat(soapTraceparent).as("SOAP header traceparent").isNotNull();
        assertThat(soapTracestate).as("SOAP header tracestate").isNotNull().contains("vendor=value");

        String[] parts = soapTraceparent.split("-");
        assertThat(parts).as("W3C traceparent format").hasSize(4);
        assertThat(parts[0]).isEqualTo("00");
        assertThat(parts[1]).as("traceId is continued").isEqualTo(INCOMING_TRACE_ID);
        assertThat(parts[2]).as("SOAP spanId")
                .matches("[0-9a-f]{16}")
                .isNotEqualTo(INCOMING_PARENT_SPAN_ID)
                .isNotEqualTo("0000000000000000");
        assertThat(parts[3]).isEqualTo("01");

        String soapSpanId = parts[2];
        SpanData soapSpan = awaitSpanById(soapSpanId, Duration.ofSeconds(2));
        assertThat(soapSpan).as("span referenced by the SOAP traceparent").isNotNull();
        assertThat(soapSpan.getTraceId()).isEqualTo(INCOMING_TRACE_ID);
        assertThat(soapSpan.getSpanId()).isEqualTo(soapSpanId);
        assertThat(soapSpan.getParentSpanId())
                .isNotBlank()
                .isNotEqualTo(INCOMING_PARENT_SPAN_ID);

        SpanData frontendSpan = awaitSpanWithCorrelationId(
                soapSpan.getParentSpanId(), correlationId, Duration.ofSeconds(2));
        assertThat(frontendSpan)
                .as("SOAP traceparent must be a child span of the frontend span tagged with correlationId")
                .isNotNull();
        assertThat(frontendSpan.getTraceId()).isEqualTo(INCOMING_TRACE_ID);
        assertThat(frontendSpan.getSpanId())
                .hasSize(16)
                .isNotEqualTo(INCOMING_PARENT_SPAN_ID)
                .isNotEqualTo(soapSpanId);
        assertThat(frontendSpan.getSpanContext().getTraceState().get("vendor")).isEqualTo("value");
        assertThat(frontendSpan.getAttributes().get(AttributeKey.stringKey("correlationId")))
                .as("frontend span correlationId attribute")
                .isEqualTo(correlationId);
        assertThat(awaitAnySpanWithParent(INCOMING_PARENT_SPAN_ID, Duration.ofSeconds(2)))
                .as("a frontend span continues the incoming trace")
                .isNotNull();
    }

    private SpanData awaitSpanWithCorrelationId(String spanId, String correlationId, Duration timeout)
            throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            for (SpanData span : spanCapture.spans()) {
                if (spanId.equals(span.getSpanId())
                        && correlationId.equals(span.getAttributes().get(AttributeKey.stringKey("correlationId")))) {
                    return span;
                }
            }
            Thread.sleep(25);
        }
        return null;
    }

    private SpanData awaitAnySpanWithParent(String parentSpanId, Duration timeout)
            throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            for (SpanData span : spanCapture.spans()) {
                if (parentSpanId.equals(span.getParentSpanId())) {
                    return span;
                }
            }
            Thread.sleep(25);
        }
        return null;
    }

    private SpanData awaitSpanById(String spanId, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            for (SpanData span : spanCapture.spans()) {
                if (spanId.equals(span.getSpanId())) {
                    return span;
                }
            }
            Thread.sleep(25);
        }
        return null;
    }

    static final class SpanCapture {

        private final List<SpanData> spans = new CopyOnWriteArrayList<>();

        void addAll(Collection<SpanData> captured) {
            spans.addAll(captured);
        }

        List<SpanData> spans() {
            return List.copyOf(spans);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TracingCaptureConfiguration {

        @Bean
        SpanCapture spanCapture() {
            return new SpanCapture();
        }

        @Bean
        SpanProcessor spanCaptureProcessor(SpanCapture spanCapture) {
            SpanExporter exporter = new SpanExporter() {
                @Override
                public CompletableResultCode export(Collection<SpanData> spans) {
                    spanCapture.addAll(spans);
                    return CompletableResultCode.ofSuccess();
                }

                @Override
                public CompletableResultCode flush() {
                    return CompletableResultCode.ofSuccess();
                }

                @Override
                public CompletableResultCode shutdown() {
                    return CompletableResultCode.ofSuccess();
                }
            };
            return SimpleSpanProcessor.create(exporter);
        }
    }
}
