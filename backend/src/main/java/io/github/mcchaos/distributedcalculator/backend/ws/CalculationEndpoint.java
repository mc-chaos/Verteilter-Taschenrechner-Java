package io.github.mcchaos.distributedcalculator.backend.ws;

import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationException;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationRepository;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationService;
import io.github.mcchaos.distributedcalculator.backend.calculation.Calculator;
import io.github.mcchaos.distributedcalculator.backend.reply.ReplyPublisher;
import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapPropagator;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.xml.namespace.QName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.soap.SoapHeaderElement;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.server.endpoint.annotation.SoapHeader;
import org.w3c.dom.Element;

/**
 * One-way SOAP endpoint for {@code calculate}.
 *
 * <p>The SOAP call has no response: the result or a generic error code is
 * published to the JMS reply queue, keyed by the correlation ID from the
 * SOAP header.</p>
 */
@Endpoint
public class CalculationEndpoint {

    private static final Logger LOG = LoggerFactory.getLogger(CalculationEndpoint.class);

    private static final String NAMESPACE = CalculationContract.NAMESPACE;

    private static final String TRACE_PARENT = "traceparent";

    private static final QName TRACE_PARENT_QNAME = new QName(NAMESPACE, TRACE_PARENT);

    /** Width of {@code correlation_id VARCHAR(255)}. */
    private static final int MAX_CORRELATION_ID_LENGTH = 255;

    private static final TextMapPropagator PROPAGATOR = W3CTraceContextPropagator.getInstance();

    private static final TextMapGetter<Map<String, String>> MAP_GETTER = new TextMapGetter<>() {
        @Override
        public Iterable<String> keys(Map<String, String> carrier) {
            return carrier.keySet();
        }

        @Override
        public String get(Map<String, String> carrier, String key) {
            return carrier == null ? null : carrier.get(key);
        }
    };

    private final Calculator calculator;
    private final CalculationRepository calculationRepository;
    private final ReplyPublisher replyPublisher;
    private final ObjectProvider<Tracer> tracerProvider;

    public CalculationEndpoint(Calculator calculator,
                               CalculationRepository calculationRepository,
                               ReplyPublisher replyPublisher,
                               ObjectProvider<Tracer> tracerProvider) {
        this.calculator = calculator;
        this.calculationRepository = calculationRepository;
        this.replyPublisher = replyPublisher;
        this.tracerProvider = tracerProvider;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = CalculationContract.REQUEST_ELEMENT)
    public void calculate(
            @RequestPayload Element request,
            @SoapHeader("{" + NAMESPACE + "}" + CalculationContract.CORRELATION_ID_ELEMENT)
            SoapHeaderElement correlationHeader,
            MessageContext messageContext) {

        String correlationId = correlationId(correlationHeader);
        Context parentContext = extractTraceParent(messageContext);
        Tracer tracer = tracerProvider.getIfAvailable();
        if (tracer == null) {
            try (Scope ignored = parentContext.makeCurrent()) {
                handle(request, correlationId);
            }
            return;
        }
        try (Scope ignored = parentContext.makeCurrent()) {
            Span span = tracer.nextSpan().name("calculate").start();
            try (Tracer.SpanInScope spanInScope = tracer.withSpan(span)) {
                tagCorrelationId(span, correlationId);
                handle(request, correlationId);
            } finally {
                span.end();
            }
        }
    }

    private void handle(Element request, String correlationId) {
        String a = childText(request, "a");
        String b = childText(request, "b");
        String operator = childText(request, "operator");
        String owner = tokenSubject();
        try {
            CalculationService.Evaluation evaluation = calculator.evaluate(a, b, operator);
            persist(() -> calculationRepository.saveDone(evaluation, owner, correlationId));
            replyPublisher.publishResult(correlationId, evaluation.result());
        } catch (CalculationException error) {
            persist(() -> calculationRepository.saveError(
                    nonNull(a), nonNull(b), nonNull(operator), owner, correlationId, error.code()));
            replyPublisher.publishError(correlationId, error.code());
        }
    }

    /**
     * Writes the row before the reply is published. A unique conflict means
     * the frontend timeout transaction already stored a row for this
     * correlation ID; the existing row wins and only a generic log entry
     * remains, with no user-visible detail.
     */
    private static void persist(Runnable write) {
        try {
            write.run();
        } catch (DuplicateKeyException duplicate) {
            LOG.info("calculation row already stored for this correlation ID; keeping the existing row");
        }
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }

    /**
     * Extracts the W3C {@code traceparent} SOAP header into the current context
     * so the backend span continues the frontend trace.
     */
    private static Context extractTraceParent(MessageContext messageContext) {
        Context context = Context.current();
        if (!(messageContext.getRequest() instanceof SoapMessage soapMessage)) {
            return context;
        }
        org.springframework.ws.soap.SoapHeader header = soapMessage.getSoapHeader();
        if (header == null) {
            return context;
        }
        Iterator<SoapHeaderElement> elements = header.examineAllHeaderElements();
        while (elements.hasNext()) {
            SoapHeaderElement element = elements.next();
            if (TRACE_PARENT_QNAME.equals(element.getName())) {
                String value = element.getText();
                if (value != null && !value.isBlank()) {
                    Map<String, String> carrier = Map.of(TRACE_PARENT, value.trim());
                    return PROPAGATOR.extract(context, carrier, MAP_GETTER);
                }
            }
        }
        return context;
    }

    private static String correlationId(SoapHeaderElement header) {
        String value = header == null ? null : header.getText();
        if (value == null || value.isBlank()) {
            throw new MissingCorrelationIdException();
        }
        String correlationId = value.trim();
        if (correlationId.length() > MAX_CORRELATION_ID_LENGTH) {
            // The column is correlation_id VARCHAR(255): a longer value would
            // fail in the repository as an unhandled server fault.
            throw new InvalidCorrelationIdException();
        }
        try {
            UUID.fromString(correlationId);
        } catch (IllegalArgumentException notAUuid) {
            throw new InvalidCorrelationIdException();
        }
        return correlationId;
    }

    private static String childText(Element parent, String localName) {
        var nodes = parent.getElementsByTagNameNS(NAMESPACE, localName);
        return nodes.getLength() == 0 ? null : nodes.item(0).getTextContent();
    }

    /**
     * The owner of a write is the {@code sub} of the token validated by the
     * security filter before dispatch, never a value from the SOAP request.
     */
    private static String tokenSubject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            String subject = jwtAuthentication.getToken().getSubject();
            if (subject != null && !subject.isBlank()) {
                return subject;
            }
        }
        throw new IllegalStateException("no validated token subject in the security context");
    }

    private static void tagCorrelationId(Span span, String correlationId) {
        if (correlationId == null) {
            return;
        }
        span.tag("correlationId", correlationId);
        span.tag("correlation.id", correlationId);
    }
}
