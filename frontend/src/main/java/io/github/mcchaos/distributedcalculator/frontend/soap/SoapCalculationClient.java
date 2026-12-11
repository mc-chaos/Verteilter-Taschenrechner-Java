package io.github.mcchaos.distributedcalculator.frontend.soap;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.validation.CalculationInputValidator.ValidatedInput;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPEnvelope;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPHeader;
import jakarta.xml.soap.SOAPHeaderElement;
import jakarta.xml.soap.SOAPMessage;
import java.io.IOException;
import java.net.URI;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.transport.WebServiceConnection;
import org.springframework.ws.transport.WebServiceMessageSender;

/**
 * Sends the calculation one-way over SOAP.
 *
 * <p>The envelope uses the contract namespace; the correlation ID travels in
 * the SOAP header, and the current trace context is forwarded as
 * {@code traceparent}.</p>
 */
@Component
public class SoapCalculationClient {

    /** SOAP action declared by the hand-maintained WSDL. */
    public static final String SOAP_ACTION = CalculationContract.NAMESPACE + "/" + CalculationContract.CALCULATE;

    private final WebServiceTemplate template;
    private final ObjectProvider<Tracer> tracerProvider;
    private final String backendUri;

    public SoapCalculationClient(WebServiceTemplate calculatorWebServiceTemplate,
                                 ObjectProvider<Tracer> tracerProvider,
                                 @Value("${calculator.backend.uri:http://backend:8081/ws}") String backendUri) {
        this.template = calculatorWebServiceTemplate;
        this.tracerProvider = tracerProvider;
        this.backendUri = backendUri;
    }

    public void send(String correlationId, ValidatedInput input) {
        WebServiceMessage message = template.getMessageFactory().createWebServiceMessage();
        write(message, correlationId, input);
        WebServiceMessageSender sender = template.getMessageSenders()[0];
        try (WebServiceConnection connection = sender.createConnection(URI.create(backendUri))) {
            connection.send(message);
            if (connection.hasError()) {
                throw new IllegalStateException("SOAP request rejected");
            }
        } catch (IOException error) {
            throw new IllegalStateException("SOAP request failed", error);
        }
    }

    private void write(WebServiceMessage message, String correlationId, ValidatedInput input) {
        SaajSoapMessage soapMessage = (SaajSoapMessage) message;
        soapMessage.setSoapAction(SOAP_ACTION);
        try {
            SOAPMessage saaj = soapMessage.getSaajMessage();
            SOAPEnvelope envelope = saaj.getSOAPPart().getEnvelope();
            SOAPHeader header = envelope.getHeader();
            if (header == null) {
                header = envelope.addHeader();
            }
            SOAPHeaderElement correlation = header.addHeaderElement(
                    envelope.createName(CalculationContract.CORRELATION_ID_ELEMENT, "calc", CalculationContract.NAMESPACE));
            correlation.addTextNode(correlationId);
            addTraceParent(envelope, header);

            SOAPBody body = envelope.getBody();
            SOAPElement request = body.addChildElement(
                    envelope.createName(CalculationContract.REQUEST_ELEMENT, "calc", CalculationContract.NAMESPACE));
            request.addChildElement(envelope.createName("a", "calc", CalculationContract.NAMESPACE))
                    .addTextNode(input.a());
            request.addChildElement(envelope.createName("b", "calc", CalculationContract.NAMESPACE))
                    .addTextNode(input.b());
            request.addChildElement(envelope.createName("operator", "calc", CalculationContract.NAMESPACE))
                    .addTextNode(input.operator());
        } catch (SOAPException error) {
            throw new IllegalStateException("SOAP request could not be built", error);
        }
    }

    private void addTraceParent(SOAPEnvelope envelope, SOAPHeader header) throws SOAPException {
        Tracer tracer = tracerProvider.getIfAvailable();
        Span span = tracer == null ? null : tracer.currentSpan();
        if (span == null) {
            return;
        }
        TraceContext context = span.context();
        SOAPHeaderElement traceParent = header.addHeaderElement(
                envelope.createName("traceparent", "calc", CalculationContract.NAMESPACE));
        traceParent.addTextNode("00-" + context.traceId() + "-" + context.spanId() + "-01");
    }
}
