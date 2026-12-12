package io.github.mcchaos.distributedcalculator.frontend.reply;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import jakarta.jms.MessageConsumer;
import jakarta.jms.Queue;
import jakarta.jms.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReplyConsumerTest {

    private ConnectionFactory connectionFactory;
    private PendingResults pending;
    private ReplyConsumer replyConsumer;

    @BeforeEach
    void setUp() {
        connectionFactory = mock(ConnectionFactory.class);
        pending = mock(PendingResults.class);
        replyConsumer = new ReplyConsumer(connectionFactory, pending);
    }

    @Test
    void startFailureClosesTheConnectionAndTheNextArmUsesAFreshOne() throws JMSException {
        Connection broken = mock(Connection.class);
        Connection healthy = mock(Connection.class);
        Session session = mock(Session.class);
        Queue queue = mock(Queue.class);
        MessageConsumer consumer = mock(MessageConsumer.class);
        when(connectionFactory.createConnection()).thenReturn(broken, healthy);
        doThrow(new JMSException("start failed")).when(broken).start();
        when(healthy.createSession(false, Session.AUTO_ACKNOWLEDGE)).thenReturn(session);
        when(session.createQueue(CalculationContract.REPLY_QUEUE)).thenReturn(queue);
        when(session.createConsumer(eq(queue), anyString())).thenReturn(consumer);

        assertThatThrownBy(() -> replyConsumer.arm("id-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("could not be armed");

        verify(broken).close();

        replyConsumer.arm("id-2");

        verify(connectionFactory, times(2)).createConnection();
        verify(healthy).start();
        verify(pending).arm(eq("id-2"), any(Runnable.class));
    }

    @Test
    void duplicateCorrelationIdIsRejectedAndTheSecondConsumerClosed() throws JMSException {
        Connection connection = mock(Connection.class);
        Session first = mock(Session.class);
        Session second = mock(Session.class);
        Queue queue = mock(Queue.class);
        MessageConsumer firstConsumer = mock(MessageConsumer.class);
        MessageConsumer secondConsumer = mock(MessageConsumer.class);
        when(connectionFactory.createConnection()).thenReturn(connection);
        when(connection.createSession(false, Session.AUTO_ACKNOWLEDGE)).thenReturn(first, second);
        when(first.createQueue(CalculationContract.REPLY_QUEUE)).thenReturn(queue);
        when(second.createQueue(CalculationContract.REPLY_QUEUE)).thenReturn(queue);
        when(first.createConsumer(eq(queue), anyString())).thenReturn(firstConsumer);
        when(second.createConsumer(eq(queue), anyString())).thenReturn(secondConsumer);

        replyConsumer.arm("duplicate");

        assertThatThrownBy(() -> replyConsumer.arm("duplicate"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already armed");

        verify(secondConsumer).close();
        verify(second).close();
        verify(pending, times(1)).arm(eq("duplicate"), any(Runnable.class));
        assertThat(firstConsumer).isNotNull();
    }
}
