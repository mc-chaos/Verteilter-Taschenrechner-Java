package io.github.mcchaos.distributedcalculator.backend.ws;

import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationException;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationRepository;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationService;
import io.github.mcchaos.distributedcalculator.backend.reply.ReplyPublisher;
import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.soap.SoapHeaderElement;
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

    private static final String NAMESPACE = CalculationContract.NAMESPACE;

    private final CalculationService calculationService;
    private final CalculationRepository calculationRepository;
    private final ReplyPublisher replyPublisher;
    private final ObjectProvider<Tracer> tracerProvider;

    public CalculationEndpoint(CalculationService calculationService,
                               CalculationRepository calculationRepository,
                               ReplyPublisher replyPublisher,
                               ObjectProvider<Tracer> tracerProvider) {
        this.calculationService = calculationService;
        this.calculationRepository = calculationRepository;
        this.replyPublisher = replyPublisher;
        this.tracerProvider = tracerProvider;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = CalculationContract.REQUEST_ELEMENT)
    public void calculate(
            @RequestPayload Element request,
            @SoapHeader("{" + NAMESPACE + "}" + CalculationContract.CORRELATION_ID_ELEMENT)
            SoapHeaderElement correlationHeader) {

        String correlationId = correlationId(correlationHeader);
        tagCorrelationId(correlationId);

        try {
            CalculationService.Evaluation evaluation = calculationService.evaluate(
                    childText(request, "a"),
                    childText(request, "b"),
                    childText(request, "operator"));
            calculationRepository.save(evaluation);
            replyPublisher.publishResult(correlationId, evaluation.result());
        } catch (CalculationException error) {
            replyPublisher.publishError(correlationId, error.code());
        }
    }

    private static String correlationId(SoapHeaderElement header) {
        if (header == null) {
            return null;
        }
        String value = header.getText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String childText(Element parent, String localName) {
        var nodes = parent.getElementsByTagNameNS(NAMESPACE, localName);
        return nodes.getLength() == 0 ? null : nodes.item(0).getTextContent();
    }

    private void tagCorrelationId(String correlationId) {
        if (correlationId == null) {
            return;
        }
        Tracer tracer = tracerProvider.getIfAvailable();
        if (tracer == null) {
            return;
        }
        Span span = tracer.currentSpan();
        if (span != null) {
            span.tag("correlationId", correlationId);
        }
    }
}
