package io.github.mcchaos.distributedcalculator.backend;

import io.github.mcchaos.distributedcalculator.backend.reply.ReplyPublisher;
import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "management.server.port=0",
                "spring.datasource.url=jdbc:h2:mem:backend-trace-it;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.artemis.mode=embedded",
                "spring.artemis.embedded.enabled=true",
                "spring.artemis.embedded.persistent=false",
                "spring.artemis.embedded.queues=calculator.results",
                "spring.artemis.user=",
                "spring.artemis.password=",
                "management.tracing.enabled=true",
                "management.tracing.sampling.probability=1.0",
                "management.tracing.export.otlp.enabled=false"
        })
@Import(TracePropagationIntegrationTest.TracingCaptureConfiguration.class)
class TracePropagationIntegrationTest {

    private static final String LOOPBACK_HOST = InetAddress.getLoopbackAddress().getHostAddress();
    private static final String NAMESPACE = CalculationContract.NAMESPACE;
    private static final String CORRELATION_ID = "33333333-3333-4333-8333-333333333333";
    private static final String INCOMING_TRACE_ID = "4bf92f3577b34da6" + "a3ce929d0e0e4736";
    private static final String INCOMING_PARENT_SPAN_ID = "00f067aa0ba902b7";
    private static final String TRACEPARENT = "00-" + INCOMING_TRACE_ID + "-" + INCOMING_PARENT_SPAN_ID + "-01";
    private static final String TRACESTATE = "vendor=value";

    @LocalServerPort
    private int serverPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Tracer tracer;

    @Autowired
    private SpanCapture spanCapture;

    @MockitoBean
    private ReplyPublisher replyPublisher;

    private final AtomicReference<String> publicationTraceId = new AtomicReference<>();
    private final AtomicReference<String> publicationSpanId = new AtomicReference<>();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM calculation");
        publicationTraceId.set(null);
        publicationSpanId.set(null);
        doAnswer(invocation -> {
            Span currentSpan = tracer.currentSpan();
            if (currentSpan != null) {
                publicationTraceId.set(currentSpan.context().traceId());
                publicationSpanId.set(currentSpan.context().spanId());
            }
            return null;
        }).when(replyPublisher).publishResult(anyString(), anyString());
    }

    @Test
    void continuesIncomingTraceInCalculateSpanAndPublishesWithinThatSpan() throws Exception {
        HttpResponse<String> response = postSoap(soapEnvelope());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).doesNotContain("Fault");

        SpanData calculateSpan = awaitCalculateSpan(CORRELATION_ID);
        assertThat(calculateSpan).as("a backend span named calculate with correlationId tag").isNotNull();
        assertThat(calculateSpan.getTraceId()).isEqualTo(INCOMING_TRACE_ID);
        assertThat(calculateSpan.getSpanId())
                .isNotEqualTo(INCOMING_PARENT_SPAN_ID)
                .hasSize(16)
                .isNotEqualTo("0000000000000000");
        assertThat(calculateSpan.getParentSpanId()).isEqualTo(INCOMING_PARENT_SPAN_ID);
        assertThat(calculateSpan.getSpanContext().getTraceState().get("vendor")).isEqualTo("value");
        assertThat(calculateSpan.getAttributes().get(AttributeKey.stringKey("correlationId")))
                .as("correlationId span tag")
                .isEqualTo(CORRELATION_ID);

        assertThat(publicationTraceId.get())
                .as("reply publication runs inside the incoming trace")
                .isEqualTo(INCOMING_TRACE_ID);
        assertThat(publicationSpanId.get())
                .as("reply publication runs inside the calculate span")
                .isEqualTo(calculateSpan.getSpanId());
    }

    private SpanData awaitCalculateSpan(String correlationId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (System.nanoTime() < deadline) {
            for (SpanData span : spanCapture.spans()) {
                if ("calculate".equals(span.getName())
                        && correlationId.equals(span.getAttributes().get(AttributeKey.stringKey("correlationId")))) {
                    return span;
                }
            }
            Thread.sleep(25);
        }
        return null;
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

    private static String soapEnvelope() {
        return """
                <env:Envelope xmlns:env="http://schemas.xmlsoap.org/soap/envelope/"
                              xmlns:cal="urn:mcchaos:calculator">
                  <env:Header>
                    <cal:correlationId>%s</cal:correlationId>
                    <cal:traceparent>%s</cal:traceparent>
                    <cal:tracestate>%s</cal:tracestate>
                  </env:Header>
                  <env:Body>
                    <cal:calculationRequest>
                      <cal:a>2</cal:a>
                      <cal:b>3</cal:b>
                      <cal:operator>add</cal:operator>
                    </cal:calculationRequest>
                  </env:Body>
                </env:Envelope>
                """.formatted(CORRELATION_ID, TRACEPARENT, TRACESTATE);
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
