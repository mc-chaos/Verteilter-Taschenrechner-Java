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

    /**
     * Creates the selector consumer and arms the 4 s timeout.
     *
     * <p>Correlation IDs are unique per request. Arming an ID that is already
     * armed is rejected with {@link IllegalStateException} rather than replacing
     * the existing consumer.</p>
     */
    public void arm(String correlationId) {
        Session session = null;
        MessageConsumer consumer = null;
        try {
            session = connection().createSession(false, Session.AUTO_ACKNOWLEDGE);
            Queue queue = session.createQueue(CalculationContract.REPLY_QUEUE);
            String selector = "JMSCorrelationID = '" + correlationId.replace("'", "''") + "'";
            consumer = session.createConsumer(queue, selector);
            consumer.setMessageListener(message -> handle(correlationId, message));
            Handle handle = new Handle(session, consumer);
            if (handles.putIfAbsent(correlationId, handle) != null) {
                closeQuietly(handle);
                throw new IllegalStateException(
                        "Reply consumer already armed for correlation id: " + correlationId);
            }
            try {
                pending.arm(correlationId, () -> disarm(correlationId));
            } catch (RuntimeException error) {
                disarm(correlationId);
                throw error;
            }
        } catch (JMSException error) {
            closeQuietly(session, consumer);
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
            Connection created = connectionFactory.createConnection();
            try {
                created.start();
            } catch (JMSException error) {
                // Never retain a half-initialised connection: close it and
                // let the next arm() attempt build a fresh one.
                closeQuietly(created);
                throw error;
            }
            connection = created;
        }
        return connection;
    }

    private static void closeQuietly(Handle handle) {
        closeQuietly(handle.session(), handle.consumer());
    }

    private static void closeQuietly(Session session, MessageConsumer consumer) {
        if (consumer != null) {
            try {
                consumer.close();
            } catch (JMSException ignored) {
                // Best effort; the session close below is the fallback.
            }
        }
        if (session != null) {
            try {
                session.close();
            } catch (JMSException ignored) {
                // Nothing left to clean up.
            }
        }
    }

    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (JMSException ignored) {
            // The caller rethrows the original failure.
        }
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
