package io.github.mcchaos.distributedcalculator.backend.ws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationException;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationRepository;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationService;
import io.github.mcchaos.distributedcalculator.backend.calculation.Calculator;
import io.github.mcchaos.distributedcalculator.backend.reply.ReplyPublisher;
import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.micrometer.tracing.Tracer;
import java.io.ByteArrayInputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.ws.context.DefaultMessageContext;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.server.endpoint.adapter.DefaultMethodEndpointAdapter;
import org.springframework.ws.server.endpoint.mapping.PayloadRootAnnotationMethodEndpointMapping;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.SoapHeaderElement;
import org.springframework.ws.soap.SoapMessage;
import org.springframework.ws.soap.SoapVersion;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.soap.server.SoapMessageDispatcher;
import org.springframework.ws.soap.server.endpoint.SimpleSoapExceptionResolver;
import org.springframework.ws.soap.server.endpoint.SoapFaultAnnotationExceptionResolver;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

class CalculationEndpointTest {

    private static final String NAMESPACE = CalculationContract.NAMESPACE;

    private static final String CORRELATION_ID = "4f0c7a9e-2b8d-4c1a-9f6e-8d3b5a2c1e07";

    private Calculator calculator;
    private CalculationRepository repository;
    private ReplyPublisher replyPublisher;
    private CalculationEndpoint endpoint;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        calculator = mock(Calculator.class);
        repository = mock(CalculationRepository.class);
        replyPublisher = mock(ReplyPublisher.class);
        ObjectProvider<Tracer> tracerProvider = mock(ObjectProvider.class);
        when(tracerProvider.getIfAvailable()).thenReturn(null);
        endpoint = new CalculationEndpoint(calculator, repository, replyPublisher, tracerProvider);
        when(calculator.evaluate("2", "3", "add"))
                .thenReturn(new CalculationService.Evaluation(
                        BigInteger.valueOf(2), BigInteger.valueOf(3), "add", "5"));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ownerComesFromTheValidatedTokenSubject() throws Exception {
        authenticate("user-1");

        endpoint.calculate(request(null), correlationHeader(CORRELATION_ID), mock(MessageContext.class));

        verify(repository).saveDone(any(CalculationService.Evaluation.class), eq("user-1"), eq(CORRELATION_ID));
        verify(replyPublisher).publishResult(CORRELATION_ID, "5");
    }

    @Test
    void requestInputCannotSetTheOwner() throws Exception {
        authenticate("user-1");

        // A forged owner element in the SOAP body must not win over the token.
        endpoint.calculate(request("attacker"), correlationHeader(CORRELATION_ID), mock(MessageContext.class));

        verify(repository).saveDone(any(CalculationService.Evaluation.class), eq("user-1"), eq(CORRELATION_ID));
    }

    @Test
    void errorCalculationIsStoredBeforeTheErrorReply() throws Exception {
        authenticate("user-1");
        when(calculator.evaluate("2", "3", "add"))
                .thenThrow(new CalculationException("DIVISION_BY_ZERO"));

        endpoint.calculate(request(null), correlationHeader(CORRELATION_ID), mock(MessageContext.class));

        var order = inOrder(repository, replyPublisher);
        order.verify(repository).saveError("2", "3", "add", "user-1", CORRELATION_ID, "DIVISION_BY_ZERO");
        order.verify(replyPublisher).publishError(CORRELATION_ID, "DIVISION_BY_ZERO");
        verify(replyPublisher, never()).publishResult(any(), any());
    }

    @Test
    void missingCorrelationHeaderIsRejectedWithAClientSoapFault() throws Exception {
        assertClientFaultForCorrelationHeader(null);
    }

    @Test
    void blankCorrelationHeaderIsRejectedWithAClientSoapFault() throws Exception {
        assertClientFaultForCorrelationHeader("   ");
    }

    @Test
    void tooLongCorrelationHeaderIsRejectedWithAClientSoapFault() throws Exception {
        assertInvalidCorrelationFault("a".repeat(300));
    }

    @Test
    void nonUuidCorrelationHeaderIsRejectedWithAClientSoapFault() throws Exception {
        assertInvalidCorrelationFault("not-a-uuid");
    }

    private void assertInvalidCorrelationFault(String correlationId) throws Exception {
        authenticate("user-1");

        SoapFault fault = dispatch(correlationId);

        assertThat(fault)
                .as("an unusable correlation header must be rejected with a SOAP fault")
                .isNotNull();
        assertThat(fault.getFaultCode())
                .as("the fault must be a client fault")
                .isEqualTo(SoapVersion.SOAP_12.getClientOrSenderFaultName());
        assertThat(fault.getFaultStringOrReason())
                .as("the fault reason must name the invalid correlation ID")
                .isEqualTo("The correlation header is not a valid UUID");
        verifyNoInteractions(repository, replyPublisher);
    }

    /**
     * Drives the request through the real Spring-WS dispatcher chain (endpoint
     * mapping, method adapter and the exception resolvers registered by
     * {@code @EnableWs}) and inspects the SOAP fault of the response.
     */
    private void assertClientFaultForCorrelationHeader(String correlationId) throws Exception {
        authenticate("user-1");

        SoapFault fault = dispatch(correlationId);

        assertThat(fault)
                .as("a missing or empty correlation header must be rejected with a SOAP fault")
                .isNotNull();
        assertThat(fault.getFaultCode())
                .as("the fault must be a client fault")
                .isEqualTo(SoapVersion.SOAP_12.getClientOrSenderFaultName());
        assertThat(fault.getFaultStringOrReason())
                .as("the fault reason is the contract for the caller")
                .isEqualTo("The correlation header is missing or empty");
        verifyNoInteractions(repository, replyPublisher);
    }

    private SoapFault dispatch(String correlationId) throws Exception {
        GenericApplicationContext context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("calculationEndpoint", endpoint);
        context.refresh();

        PayloadRootAnnotationMethodEndpointMapping mapping =
                new PayloadRootAnnotationMethodEndpointMapping();
        mapping.setApplicationContext(context);

        DefaultMethodEndpointAdapter adapter = DefaultMethodEndpointAdapter.withDefaults();
        adapter.afterPropertiesSet();

        SoapMessageDispatcher dispatcher = new SoapMessageDispatcher();
        dispatcher.setApplicationContext(context);
        dispatcher.setEndpointMappings(List.of(mapping));
        dispatcher.setEndpointAdapters(List.of(adapter));
        dispatcher.setEndpointExceptionResolvers(List.of(
                new SoapFaultAnnotationExceptionResolver(),
                new SimpleSoapExceptionResolver()));

        SaajSoapMessageFactory messageFactory = new SaajSoapMessageFactory();
        messageFactory.setSoapVersion(SoapVersion.SOAP_12);
        messageFactory.afterPropertiesSet();

        MessageContext messageContext = new DefaultMessageContext(
                messageFactory.createWebServiceMessage(new ByteArrayInputStream(
                        soapRequest(correlationId).getBytes(StandardCharsets.UTF_8))),
                messageFactory);
        dispatcher.receive(messageContext);

        return ((SoapMessage) messageContext.getResponse()).getSoapBody().getFault();
    }

    private static String soapRequest(String correlationId) {
        String header = correlationId == null
                ? ""
                : "<cal:correlationId>" + correlationId + "</cal:correlationId>";
        return """
                <env:Envelope xmlns:env="http://www.w3.org/2003/05/soap-envelope"
                              xmlns:cal="urn:mcchaos:calculator">
                  <env:Header>%s</env:Header>
                  <env:Body>
                    <cal:calculationRequest>
                      <cal:a>2</cal:a>
                      <cal:b>3</cal:b>
                      <cal:operator>add</cal:operator>
                    </cal:calculationRequest>
                  </env:Body>
                </env:Envelope>
                """.formatted(header);
    }

    private static void authenticate(String subject) {
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .header("typ", "at+jwt")
                .issuer("https://localhost:8443/auth/v1/")
                .subject(subject)
                .audience(List.of("backend"))
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private static SoapHeaderElement correlationHeader(String correlationId) {
        SoapHeaderElement header = mock(SoapHeaderElement.class);
        when(header.getText()).thenReturn(correlationId);
        return header;
    }

    private static Element request(String owner) throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder().newDocument();
        Element request = document.createElementNS(NAMESPACE, "calculate");
        request.appendChild(text(document, "a", "2"));
        request.appendChild(text(document, "b", "3"));
        request.appendChild(text(document, "operator", "add"));
        if (owner != null) {
            request.appendChild(text(document, "owner", owner));
        }
        return request;
    }

    private static Element text(Document document, String name, String value) {
        Element element = document.createElementNS(NAMESPACE, name);
        element.setTextContent(value);
        return element;
    }
}
