package io.github.mcchaos.distributedcalculator.frontend.reply;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import jakarta.annotation.PreDestroy;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Queue;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import java.io.StringReader;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Per-request reply consumer on {@code calculator.results}.
 *
 * <p>The consumer is created and armed before the SOAP request is sent and
 * removed after the reply or the 4 s timeout. A JMS selector on
 * {@code JMSCorrelationID} isolates concurrent requests.</p>
 */
@Component
public class ReplyConsumer {

    private record Handle(Session session, MessageConsumer consumer) {
    }

    private final ConnectionFactory connectionFactory;
    private final PendingResults pending;
    private final Map<String, Handle> handles = new ConcurrentHashMap<>();
    private Connection connection;

    public ReplyConsumer(ConnectionFactory connectionFactory, PendingResults pending) {
        this.connectionFactory = connectionFactory;
        this.pending = pending;
    }

    /** Creates the selector consumer and arms the 4 s timeout. */
    public void arm(String correlationId) {
        try {
            Session session = connection().createSession(false, Session.AUTO_ACKNOWLEDGE);
            Queue queue = session.createQueue(CalculationContract.REPLY_QUEUE);
            String selector = "JMSCorrelationID = '" + correlationId.replace("'", "''") + "'";
            MessageConsumer consumer = session.createConsumer(queue, selector);
            consumer.setMessageListener(message -> handle(correlationId, message));
            handles.put(correlationId, new Handle(session, consumer));
            pending.arm(correlationId, () -> disarm(correlationId));
        } catch (JMSException error) {
            disarm(correlationId);
            throw new IllegalStateException("Reply consumer could not be armed", error);
        }
    }

    /** Removes the consumer after success or timeout. */
    public void disarm(String correlationId) {
        Handle handle = handles.remove(correlationId);
        if (handle == null) {
            return;
        }
        try {
            handle.consumer().close();
        } catch (JMSException ignored) {
            // The session close below is the fallback.
        }
        try {
            handle.session().close();
        } catch (JMSException ignored) {
            // Nothing left to clean up.
        }
    }

    private void handle(String correlationId, Message message) {
        try {
            if (message instanceof TextMessage text) {
                Reply reply = parse(text.getText());
                pending.complete(correlationId, reply.result(), reply.errorCode());
            } else {
                pending.complete(correlationId, null, "INVALID_REPLY");
            }
        } catch (Exception error) {
            pending.complete(correlationId, null, "INVALID_REPLY");
        } finally {
            disarm(correlationId);
        }
    }

    private synchronized Connection connection() throws JMSException {
        if (connection == null) {
            connection = connectionFactory.createConnection();
            connection.start();
        }
        return connection;
    }

    private record Reply(String result, String errorCode) {
    }

    private static Reply parse(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        Document document = factory.newDocumentBuilder()
                .parse(new InputSource(new StringReader(xml)));
        return new Reply(
                text(document, "result"),
                text(document, "errorCode"));
    }

    private static String text(Document document, String localName) {
        NodeList nodes = document.getElementsByTagNameNS(CalculationContract.NAMESPACE, localName);
        if (nodes.getLength() == 0) {
            nodes = document.getElementsByTagName(localName);
        }
        String value = nodes.getLength() == 0 ? null : nodes.item(0).getTextContent();
        return value == null || value.isBlank() ? null : value.trim();
    }

    @PreDestroy
    void shutdown() {
        handles.keySet().forEach(this::disarm);
        if (connection != null) {
            try {
                connection.close();
            } catch (JMSException ignored) {
                // Shutdown must not fail.
            }
        }
    }
}
