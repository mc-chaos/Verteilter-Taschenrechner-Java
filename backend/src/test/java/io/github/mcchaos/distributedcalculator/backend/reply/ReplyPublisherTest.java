package io.github.mcchaos.distributedcalculator.backend.reply;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessageCreator;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReplyPublisherTest {

    private static final String CORRELATION_ID = "123e4567-e89b-12d3-a456-426614174000";
    private static final String NAMESPACE = CalculationContract.NAMESPACE;

    private JmsTemplate jmsTemplate;
    private ReplyPublisher publisher;

    @BeforeEach
    void setUp() {
        jmsTemplate = mock(JmsTemplate.class);
        publisher = new ReplyPublisher(jmsTemplate);
    }

    @Test
    void publishesDoneReplyAsXmlTextMessageToReplyQueue() throws Exception {
        publisher.publishResult(CORRELATION_ID, "5");

        CapturedMessage captured = capturePublishedMessage();

        assertThat(captured.body()).isNotBlank();
        Document document = parse(captured.body());
        Element root = document.getDocumentElement();
        assertThat(root.getNamespaceURI()).isEqualTo(NAMESPACE);
        assertThat(root.getLocalName()).isEqualTo("calculationResponse");
        assertThat(childText(root, "result")).isEqualTo("5");
        assertThat(childText(root, "errorCode")).isNull();

        verify(captured.message()).setJMSCorrelationID(CORRELATION_ID);
        verify(captured.message()).setBooleanProperty("error", false);
    }

    @Test
    void publishesErrorReplyWithErrorFlagAndGenericCode() throws Exception {
        publisher.publishError(CORRELATION_ID, CalculationContract.ERROR_INVALID_OPERAND);

        CapturedMessage captured = capturePublishedMessage();

        Document document = parse(captured.body());
        Element root = document.getDocumentElement();
        assertThat(root.getNamespaceURI()).isEqualTo(NAMESPACE);
        assertThat(root.getLocalName()).isEqualTo("calculationResponse");
        assertThat(childText(root, "result")).isNull();
        assertThat(childText(root, "errorCode"))
                .isEqualTo(CalculationContract.ERROR_INVALID_OPERAND);

        verify(captured.message()).setJMSCorrelationID(CORRELATION_ID);
        verify(captured.message()).setBooleanProperty("error", true);
    }

    @Test
    void publishesDivisionByZeroGuardErrorWithGenericCode() throws Exception {
        publisher.publishError(CORRELATION_ID, CalculationContract.ERROR_DIVISION_BY_ZERO);

        CapturedMessage captured = capturePublishedMessage();

        Document document = parse(captured.body());
        Element root = document.getDocumentElement();
        assertThat(childText(root, "result")).isNull();
        assertThat(childText(root, "errorCode"))
                .isEqualTo(CalculationContract.ERROR_DIVISION_BY_ZERO);

        verify(captured.message()).setBooleanProperty("error", true);
    }

    private CapturedMessage capturePublishedMessage() throws Exception {
        ArgumentCaptor<MessageCreator> creatorCaptor = ArgumentCaptor.forClass(MessageCreator.class);

        verify(jmsTemplate).send(eq(CalculationContract.REPLY_QUEUE), creatorCaptor.capture());

        AtomicReference<String> body = new AtomicReference<>();
        TextMessage message = mock(TextMessage.class);
        Session session = mock(Session.class);

        when(session.createTextMessage(anyString())).thenAnswer(invocation -> {
            body.set(invocation.getArgument(0));
            return message;
        });
        when(session.createTextMessage()).thenReturn(message);
        doAnswer(invocation -> {
            body.set(invocation.getArgument(0));
            return null;
        }).when(message).setText(anyString());
        when(message.getText()).thenAnswer(invocation -> body.get());

        creatorCaptor.getValue().createMessage(session);

        return new CapturedMessage(message, body.get());
    }

    private static Document parse(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private static String childText(Element root, String localName) {
        List<Element> children = new ArrayList<>();
        for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && NAMESPACE.equals(element.getNamespaceURI())) {
                children.add(element);
            }
        }
        for (Element child : children) {
            if (localName.equals(child.getLocalName())) {
                return child.getTextContent();
            }
        }
        return null;
    }

    private record CapturedMessage(TextMessage message, String body) {
    }
}
