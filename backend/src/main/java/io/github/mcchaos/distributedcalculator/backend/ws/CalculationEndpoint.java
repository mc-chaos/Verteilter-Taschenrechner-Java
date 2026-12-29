package io.github.mcchaos.distributedcalculator.backend.ws;

import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationRepository;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationService;
import io.github.mcchaos.distributedcalculator.backend.reply.ReplyPublisher;
import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.contract.CalculationRequest;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import java.util.Iterator;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.soap.SoapHeader;
import org.springframework.ws.soap.SoapHeaderElement;
import org.springframework.ws.soap.SoapMessage;

/**
 * One-way SOAP endpoint: validates protocol headers, computes, persists and
 * publishes the reply inside the continued trace span.
 */
@Endpoint
public class CalculationEndpoint {

    private static final Pattern TRACE_ID = Pattern.compile("[0-9a-f]{32}");
    private static final Pattern SPAN_ID = Pattern.compile("[0-9a-f]{16}");
    private static final Pattern FLAGS = Pattern.compile("[0-9a-f]{2}");
    private static final String ZERO_TRACE_ID = "0".repeat(32);
    private static final String ZERO_SPAN_ID = "0".repeat(16);

    private final CalculationService calculationService;
    private final CalculationRepository repository;
    private final ReplyPublisher replyPublisher;
    private final Tracer tracer;

    public CalculationEndpoint(CalculationService calculationService,
            CalculationRepository repository, ReplyPublisher replyPublisher,
            ObjectProvider<Tracer> tracerProvider) {
        this.calculationService = calculationService;
        this.repository = repository;
        this.replyPublisher = replyPublisher;
        this.tracer = tracerProvider.getIfAvailable(
                () -> GlobalOpenTelemetry.getTracer("backend"));
    }

    @PayloadRoot(namespace = CalculationContract.NAMESPACE,
            localPart = CalculationContract.REQUEST_ELEMENT)
    public void calculate(@RequestPayload CalculationRequest request,
            MessageContext messageContext) {
        if (!(messageContext.getRequest() instanceof SoapMessage soapMessage)) {
            throw new ProtocolException("SOAP request expected");
        }
        SoapHeaders headers = readHeaders(soapMessage);
        if (headers.correlationId() == null || headers.correlationId().isBlank()) {
            throw new ProtocolException("correlationId header required");
        }

        Context parentContext = parseParentContext(headers.traceparent(), headers.tracestate());
        var spanBuilder = tracer.spanBuilder(CalculationContract.OPERATION)
                .setSpanKind(SpanKind.SERVER)
                .setAttribute(CalculationContract.CORRELATION_HEADER, headers.correlationId());
        if (parentContext != null) {
            spanBuilder.setParent(parentContext);
        }
        Span span = spanBuilder.startSpan();
        try (Scope ignored = span.storeInContext(Context.root()).makeCurrent()) {
            CalculationResponse response = calculationService.calculate(
                    request.getA(), request.getB(), request.getOperator());
            repository.save(request.getA(), request.getB(), request.getOperator(),
                    headers.correlationId(), response);
            if (response.getErrorCode() != null) {
                replyPublisher.publishError(headers.correlationId(), response.getErrorCode());
            } else {
                replyPublisher.publishResult(headers.correlationId(), response.getResult());
            }
        } finally {
            span.end();
        }
    }

    private static SoapHeaders readHeaders(SoapMessage message) {
        String correlationId = null;
        String traceparent = null;
        String tracestate = null;
        SoapHeader header = message.getSoapHeader();
        if (header != null) {
            Iterator<SoapHeaderElement> elements = header.examineAllHeaderElements();
            while (elements.hasNext()) {
                SoapHeaderElement element = elements.next();
                if (!CalculationContract.NAMESPACE.equals(element.getName().getNamespaceURI())) {
                    continue;
                }
                String localName = element.getName().getLocalPart();
                String text = element.getText() == null ? null : element.getText().trim();
                if (CalculationContract.CORRELATION_HEADER.equals(localName)) {
                    correlationId = text;
                } else if (CalculationContract.TRACEPARENT_HEADER.equals(localName)) {
                    traceparent = text;
                } else if (CalculationContract.TRACESTATE_HEADER.equals(localName)) {
                    tracestate = text;
                }
            }
        }
        return new SoapHeaders(correlationId, traceparent, tracestate);
    }

    private static Context parseParentContext(String traceparent, String tracestate) {
        if (traceparent == null || traceparent.isBlank()) {
            return null;
        }
        String[] parts = traceparent.trim().toLowerCase().split("-", -1);
        if (parts.length != 4 || !"00".equals(parts[0])
                || !TRACE_ID.matcher(parts[1]).matches() || ZERO_TRACE_ID.equals(parts[1])
                || !SPAN_ID.matcher(parts[2]).matches() || ZERO_SPAN_ID.equals(parts[2])
                || !FLAGS.matcher(parts[3]).matches()) {
            return null;
        }
        TraceState state = parseTraceState(tracestate);
        SpanContext spanContext = SpanContext.createFromRemoteParent(
                parts[1], parts[2], TraceFlags.fromHex(parts[3], 0), state);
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

    private record SoapHeaders(String correlationId, String traceparent, String tracestate) {
    }
}
