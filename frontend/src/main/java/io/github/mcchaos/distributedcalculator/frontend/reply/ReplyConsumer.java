package io.github.mcchaos.distributedcalculator.frontend.reply;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.config.FrontendProperties;
import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRepository;
import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import io.github.mcchaos.distributedcalculator.frontend.validation.ValidCalculation;
import jakarta.annotation.PreDestroy;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Creates one JMS connection, session and selector consumer per request before
 * the SOAP send and waits for the matching reply or the configured timeout.
 */
@Component
public class ReplyConsumer {

    private static final Logger LOG = LoggerFactory.getLogger(ReplyConsumer.class);

    private final ConnectionFactory connectionFactory;
    private final PendingResults pendingResults;
    private final HistoryRepository historyRepository;
    private final ReplyXmlParser replyXmlParser;
    private final Duration replyTimeout;
    private final ExecutorService executor = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "jms-reply-consumer");
        thread.setDaemon(true);
        return thread;
    });

    public ReplyConsumer(ConnectionFactory connectionFactory,
            PendingResults pendingResults,
            HistoryRepository historyRepository,
            ReplyXmlParser replyXmlParser,
            FrontendProperties properties) {
        this.connectionFactory = connectionFactory;
        this.pendingResults = pendingResults;
        this.historyRepository = historyRepository;
        this.replyXmlParser = replyXmlParser;
        this.replyTimeout = properties.getReplyTimeout();
    }

    public ArmedReply arm(String correlationId, ValidCalculation calculation) {
        Connection connection = null;
        Session session = null;
        MessageConsumer consumer = null;
        try {
            connection = connectionFactory.createConnection();
            session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
            consumer = session.createConsumer(
                    session.createQueue(CalculationContract.REPLY_QUEUE),
                    "JMSCorrelationID = '" + correlationId + "'");
            connection.start();
        } catch (JMSException ex) {
            closeQuietly(consumer, session, connection);
            throw new ReplyUnavailableException("Cannot arm reply consumer", ex);
        }
        pendingResults.arm(correlationId, calculation.a(), calculation.b(), calculation.operator());
        return new ArmedReply(correlationId, connection, session, consumer,
                Instant.now().plus(replyTimeout));
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    private void awaitReply(String correlationId, Connection connection, Session session,
            MessageConsumer consumer, Instant deadline, AtomicBoolean cancelled) {
        try {
            while (!cancelled.get()) {
                Duration remaining = Duration.between(Instant.now(), deadline);
                if (remaining.isNegative() || remaining.isZero()) {
                    break;
                }
                long waitMillis = Math.min(remaining.toMillis(), 50L);
                if (waitMillis <= 0) {
                    break;
                }
                Message message = consumer.receive(waitMillis);
                if (message == null) {
                    continue;
                }
                if (Instant.now().isBefore(deadline) && processMessage(correlationId, message)) {
                    return;
                }
            }
        } catch (JMSException ex) {
            if (!cancelled.get()) {
                LOG.debug("JMS reply consumer ended: {}", ex.getClass().getSimpleName());
            }
        } finally {
            if (!cancelled.get()) {
                expire(correlationId);
            }
            closeQuietly(consumer, session, connection);
        }
    }

    private boolean processMessage(String correlationId, Message message) {
        try {
            if (!(message instanceof TextMessage textMessage)) {
                return false;
            }
            ReplyXmlParser.Reply reply = replyXmlParser.parse(textMessage.getText());
            if (reply == null) {
                return false;
            }
            return pendingResults.complete(correlationId, reply.result(), reply.errorCode()) != null;
        } catch (JMSException ex) {
            LOG.debug("Cannot read JMS reply: {}", ex.getClass().getSimpleName());
            return false;
        } catch (RuntimeException ex) {
            LOG.debug("Cannot process JMS reply: {}", ex.getClass().getSimpleName());
            return false;
        }
    }

    private void expire(String correlationId) {
        pendingResults.expire(correlationId, snapshot -> {
            try {
                historyRepository.saveTimeout(snapshot, correlationId);
            } catch (RuntimeException ex) {
                LOG.debug("Cannot persist timeout row: {}", ex.getClass().getSimpleName());
            }
        });
    }

    private static void closeQuietly(MessageConsumer consumer, Session session, Connection connection) {
        if (consumer != null) {
            try {
                consumer.close();
            } catch (JMSException ignored) {
                // ignore close failure
            }
        }
        if (session != null) {
            try {
                session.close();
            } catch (JMSException ignored) {
                // ignore close failure
            }
        }
        if (connection != null) {
            try {
                connection.close();
            } catch (JMSException ignored) {
                // ignore close failure
            }
        }
    }

    public final class ArmedReply {

        private final String correlationId;
        private final Connection connection;
        private final Session session;
        private final MessageConsumer consumer;
        private final Instant deadline;
        private final AtomicBoolean cancelled = new AtomicBoolean();

        private ArmedReply(String correlationId, Connection connection, Session session,
                MessageConsumer consumer, Instant deadline) {
            this.correlationId = correlationId;
            this.connection = connection;
            this.session = session;
            this.consumer = consumer;
            this.deadline = deadline;
        }

        public void startWaiting() {
            try {
                executor.execute(() -> awaitReply(
                        correlationId, connection, session, consumer, deadline, cancelled));
            } catch (RuntimeException ex) {
                abort();
                throw new ReplyUnavailableException("Cannot schedule reply wait", ex);
            }
        }

        public void abort() {
            cancelled.set(true);
            pendingResults.remove(correlationId);
            closeQuietly(consumer, session, connection);
        }
    }
}
