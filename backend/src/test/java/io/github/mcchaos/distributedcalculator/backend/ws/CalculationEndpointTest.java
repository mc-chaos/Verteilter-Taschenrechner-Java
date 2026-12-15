package io.github.mcchaos.distributedcalculator.backend.ws;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationException;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationRepository;
import io.github.mcchaos.distributedcalculator.backend.calculation.CalculationService;
import io.github.mcchaos.distributedcalculator.backend.calculation.Calculator;
import io.github.mcchaos.distributedcalculator.backend.reply.ReplyPublisher;
import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.micrometer.tracing.Tracer;
import java.math.BigInteger;
import java.time.Instant;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.ws.context.MessageContext;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

class CalculationEndpointTest {

    private static final String NAMESPACE = CalculationContract.NAMESPACE;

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

        endpoint.calculate(request(null), null, mock(MessageContext.class));

        verify(repository).saveDone(any(CalculationService.Evaluation.class), eq("user-1"), isNull());
        verify(replyPublisher).publishResult(null, "5");
    }

    @Test
    void requestInputCannotSetTheOwner() throws Exception {
        authenticate("user-1");

        // A forged owner element in the SOAP body must not win over the token.
        endpoint.calculate(request("attacker"), null, mock(MessageContext.class));

        verify(repository).saveDone(any(CalculationService.Evaluation.class), eq("user-1"), isNull());
    }

    @Test
    void errorCalculationIsStoredBeforeTheErrorReply() throws Exception {
        authenticate("user-1");
        when(calculator.evaluate("2", "3", "add"))
                .thenThrow(new CalculationException("DIVISION_BY_ZERO"));

        endpoint.calculate(request(null), null, mock(MessageContext.class));

        var order = inOrder(repository, replyPublisher);
        order.verify(repository).saveError("2", "3", "add", "user-1", null, "DIVISION_BY_ZERO");
        order.verify(replyPublisher).publishError(null, "DIVISION_BY_ZERO");
        verify(replyPublisher, never()).publishResult(any(), any());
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
