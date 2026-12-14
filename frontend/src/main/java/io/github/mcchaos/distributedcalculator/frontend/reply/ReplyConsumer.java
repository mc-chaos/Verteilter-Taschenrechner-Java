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
import java.util.concurrent.atomic.AtomicBoolean;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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
 *
 * <p>Before a reply is delivered its HMAC-SHA256 is verified in constant time
 * ({@link JmsHmacVerifier}). A reply with a missing, invalid or mismatched MAC
 * is discarded without resolving the pending entry, so the request runs into
 * the normal timeout path. Only the first verified reply per armed consumer is
 * accepted.</p>
 */
@Component
public class ReplyConsumer {

    /** JMS property marking an error reply; set by the backend signer. */
    static final String ERROR_PROPERTY = "error";

    private static final Logger LOG = LoggerFactory.getLogger(ReplyConsumer.class);

    private record Handle(Session session, MessageConsumer consumer, AtomicBoolean delivered) {
    }

    private final ConnectionFactory connectionFactory;
    private final PendingResults pending;
    private final JmsHmacVerifier verifier;
    private final Map<String, Handle> handles = new ConcurrentHashMap<>();
    private Connection connection;

    /** Test-only constructor without a verifier; every reply is rejected. */
    ReplyConsumer(ConnectionFactory connectionFactory, PendingResults pending) {
        this(connectionFactory, pending, null);
    }

    @Autowired
    public ReplyConsumer(ConnectionFactory connectionFactory, PendingResults pending,
                         JmsHmacVerifier verifier) {
        this.connectionFactory = connectionFactory;
        this.pending = pending;
        this.verifier = verifier;
    }

    /**
     * Creates the selector consumer and arms the 4 s timeout.
     *
     * <p>Correlation IDs are unique per request. Arming an ID that is already
     * armed is rejected with {@link IllegalStateException} rather than replacing
     * the existing consumer.</p>
     */
    public void arm(String correlationId) {
        armInternal(correlationId, null);
    }

    /**
     * Arms the consumer with the validated principal, so the in-memory entry is
     * bound to its owner at arm time (DH section 3, item 1).
     *
     * @param owner the validated principal {@code sub}, never request input
     */
    public void arm(String correlationId, String owner) {
        armInternal(correlationId, owner);
    }

    private void armInternal(String correlationId, String owner) {
        Session session = null;
        MessageConsumer consumer = null;
        try {
            session = connection().createSession(false, Session.AUTO_ACKNOWLEDGE);
            Queue queue = session.createQueue(CalculationContract.REPLY_QUEUE);
            String selector = "JMSCorrelationID = '" + correlationId.replace("'", "''") + "'";
            consumer = session.createConsumer(queue, selector);
            consumer.setMessageListener(message -> handle(correlationId, message));
            Handle handle = new Handle(session, consumer, new AtomicBoolean());
            if (handles.putIfAbsent(correlationId, handle) != null) {
                closeQuietly(handle);
                throw new IllegalStateException(
                        "Reply consumer already armed for correlation id: " + correlationId);
            }
            Runnable onTimeout = () -> disarm(correlationId);
            try {
                if (owner == null) {
                    pending.arm(correlationId, onTimeout);
                } else {
                    pending.arm(correlationId, owner, onTimeout);
                }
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
        Handle handle = handles.get(correlationId);
        if (handle == null) {
            return;
        }
        if (!verified(correlationId, message)) {
            // Discard into the timeout path: the pending entry stays armed and
            // expires after 4 s. The consumer stays armed for a later valid
            // reply rather than letting one bad message cancel the request.
            LOG.warn("JMS reply for {} rejected: missing or invalid MAC", correlationId);
            return;
        }
        try {
            Reply reply = parse(((TextMessage) message).getText());
            // At most one verified reply per armed consumer: the CAS makes a
            // second delivery a no-op even when two messages race.
            if (handle.delivered().compareAndSet(false, true)) {
                pending.complete(correlationId, reply.result(), reply.errorCode());
            }
        } catch (Exception error) {
            if (handle.delivered().compareAndSet(false, true)) {
                pending.complete(correlationId, null, "INVALID_REPLY");
            }
        } finally {
            disarm(correlationId);
        }
    }

    /**
     * Verifies the MAC over exactly the fields the backend signed: correlation
     * ID, error flag and XML payload. A non-text message, a missing property or
     * a correlation mismatch is rejected.
     */
    private boolean verified(String correlationId, Message message) {
        if (verifier == null || !(message instanceof TextMessage text)) {
            return false;
        }
        try {
            String messageCorrelationId = text.getJMSCorrelationID();
            String payload = text.getText();
            String mac = text.getStringProperty(JmsHmacVerifier.MAC_PROPERTY);
            boolean error = text.getBooleanProperty(ERROR_PROPERTY);
            return correlationId.equals(messageCorrelationId)
                    && verifier.verify(mac, messageCorrelationId, error, payload);
        } catch (JMSException error) {
            return false;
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
