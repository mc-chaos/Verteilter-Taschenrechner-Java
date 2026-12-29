package io.github.mcchaos.distributedcalculator.frontend.soap;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.config.FrontendProperties;
import io.github.mcchaos.distributedcalculator.frontend.validation.ValidCalculation;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPConstants;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPHeader;
import jakarta.xml.soap.SOAPMessage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * One-way SOAP client sending the calculation with correlation and W3C trace
 * headers derived from the current span.
 */
@Component
public class SoapClient {

    private static final Pattern TRACE_ID = Pattern.compile("[0-9a-f]{32}");
    private static final Pattern SPAN_ID = Pattern.compile("[0-9a-f]{16}");
    private static final Pattern FLAGS = Pattern.compile("[0-9a-f]{2}");
    private static final String ZERO_TRACE_ID = "0".repeat(32);
    private static final String ZERO_SPAN_ID = "0".repeat(16);

    private final ObjectProvider<OpenTelemetry> openTelemetryProvider;
    private final FrontendProperties properties;
    private final HttpClient httpClient;

    public SoapClient(ObjectProvider<OpenTelemetry> openTelemetryProvider,
            FrontendProperties properties) {
        this.openTelemetryProvider = openTelemetryProvider;
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    public void send(String correlationId, ValidCalculation calculation,
            String traceparent, String tracestate) {
        try {
            sendInternal(correlationId, calculation, traceparent, tracestate);
        } catch (SoapClientException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new SoapClientException("SOAP send failed", ex);
        }
    }

    private void sendInternal(String correlationId, ValidCalculation calculation,
            String traceparent, String tracestate) {
        OpenTelemetry openTelemetry = openTelemetryProvider.getIfAvailable(GlobalOpenTelemetry::get);
        Tracer tracer = openTelemetry.getTracer("frontend");

        Context parentContext = parseParentContext(traceparent, tracestate);
        var frontendSpanBuilder = tracer.spanBuilder(CalculationContract.OPERATION)
                .setSpanKind(SpanKind.SERVER)
                .setAttribute(CalculationContract.CORRELATION_HEADER, correlationId);
        if (parentContext != null) {
            frontendSpanBuilder.setParent(parentContext);
        }
        Span frontendSpan = frontendSpanBuilder.startSpan();
        try (Scope ignored = frontendSpan.makeCurrent()) {
            Span soapSpan = tracer.spanBuilder("soap-send")
                    .setSpanKind(SpanKind.CLIENT)
                    .startSpan();
            try (Scope soapScope = soapSpan.makeCurrent()) {
                SpanContext soapContext = soapSpan.getSpanContext();
                byte[] body = buildEnvelope(
                        correlationId,
                        calculation,
                        formatTraceparent(soapContext),
                        formatTracestate(soapContext));
                URI uri = URI.create(backendBaseUri() + "/ws");
                HttpRequest request = HttpRequest.newBuilder(uri)
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "text/xml; charset=UTF-8")
                        .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                        .build();
                try {
                    HttpResponse<Void> response = httpClient.send(
                            request, HttpResponse.BodyHandlers.discarding());
                    if (response.statusCode() != 200) {
                        throw new SoapClientException("Backend rejected request");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new SoapClientException("Interrupted", ex);
                } catch (SoapClientException ex) {
                    throw ex;
                } catch (Exception ex) {
                    throw new SoapClientException("Transport failure", ex);
                }
            } finally {
                soapSpan.end();
            }
        } finally {
            frontendSpan.end();
        }
    }

    private String backendBaseUri() {
        String base = properties.getBackend().getUri();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private static byte[] buildEnvelope(String correlationId, ValidCalculation calculation,
            String traceparent, String tracestate) {
        try {
            MessageFactory factory = MessageFactory.newInstance(SOAPConstants.SOAP_1_1_PROTOCOL);
            SOAPMessage message = factory.createMessage();
            SOAPEnvelope envelope = message.getSOAPPart().getEnvelope();
            SOAPHeader header = envelope.getHeader();
            addHeader(header, CalculationContract.CORRELATION_HEADER, correlationId, envelope);
            if (traceparent != null) {
                addHeader(header, CalculationContract.TRACEPARENT_HEADER, traceparent, envelope);
            }
            if (tracestate != null && !tracestate.isEmpty()) {
                addHeader(header, CalculationContract.TRACESTATE_HEADER, tracestate, envelope);
            }
            SOAPBody body = envelope.getBody();
            SOAPElement request = body.addChildElement(envelope.createName(
                    CalculationContract.REQUEST_ELEMENT, "cal", CalculationContract.NAMESPACE));
            request.addChildElement(envelope.createName("a", "cal", CalculationContract.NAMESPACE))
                    .addTextNode(calculation.a());
            request.addChildElement(envelope.createName("b", "cal", CalculationContract.NAMESPACE))
                    .addTextNode(calculation.b());
            request.addChildElement(envelope.createName("operator", "cal", CalculationContract.NAMESPACE))
                    .addTextNode(calculation.operator());
            message.saveChanges();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            message.writeTo(output);
            return output.toByteArray();
        } catch (Exception ex) {
            throw new SoapClientException("Cannot build SOAP envelope", ex);
        }
    }

    private static void addHeader(SOAPHeader header, String localName, String value,
            SOAPEnvelope envelope) {
        try {
            SOAPElement element = header.addHeaderElement(envelope.createName(
                    localName, "cal", CalculationContract.NAMESPACE));
            element.addTextNode(value);
        } catch (Exception ex) {
            throw new SoapClientException("Cannot build SOAP header", ex);
        }
    }

    private static String formatTraceparent(SpanContext spanContext) {
        if (!spanContext.isValid()) {
            return "00-" + ZERO_TRACE_ID + "-" + ZERO_SPAN_ID + "-00";
        }
        String flags = spanContext.isSampled() || spanContext.getTraceFlags().isSampled()
                ? "01" : "00";
        return "00-" + spanContext.getTraceId() + "-" + spanContext.getSpanId() + "-" + flags;
    }

    private static String formatTracestate(SpanContext spanContext) {
        if (!spanContext.isValid()) {
            return null;
        }
        TraceState traceState = spanContext.getTraceState();
        if (traceState.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : traceState.asMap().entrySet()) {
            if (!builder.isEmpty()) {
                builder.append(',');
            }
            builder.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return builder.toString();
    }

    private static Context parseParentContext(String traceparent, String tracestate) {
        if (traceparent == null || traceparent.isBlank()) {
            return null;
        }
        String[] parts = traceparent.trim().toLowerCase(Locale.ROOT).split("-", -1);
        if (parts.length != 4 || !"00".equals(parts[0])
                || !TRACE_ID.matcher(parts[1]).matches() || ZERO_TRACE_ID.equals(parts[1])
                || !SPAN_ID.matcher(parts[2]).matches() || ZERO_SPAN_ID.equals(parts[2])
                || !FLAGS.matcher(parts[3]).matches()) {
            return null;
        }
        SpanContext spanContext = SpanContext.createFromRemoteParent(
                parts[1], parts[2], TraceFlags.fromHex(parts[3], 0), parseTraceState(tracestate));
        if (!spanContext.isValid()) {
            return null;
        }
        return Context.root().with(Span.wrap(spanContext));
    }

    private static TraceState parseTraceState(String tracestate) {
        if (tracestate == null || tracestate.isBlank()) {
            return TraceState.getDefault();
        }
        try {
            var builder = TraceState.builder();
            for (String entry : tracestate.split(",")) {
                int separator = entry.indexOf('=');
                if (separator > 0) {
                    builder.put(entry.substring(0, separator).trim(),
                            entry.substring(separator + 1).trim());
                }
            }
            return builder.build();
        } catch (RuntimeException ex) {
            return TraceState.getDefault();
        }
    }
}
