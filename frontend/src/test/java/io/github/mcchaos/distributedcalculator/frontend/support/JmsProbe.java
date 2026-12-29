package io.github.mcchaos.distributedcalculator.frontend.support;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.Message;
import org.springframework.jms.core.JmsTemplate;

public final class JmsProbe {

    private final JmsTemplate jmsTemplate;

    public JmsProbe(ConnectionFactory connectionFactory) {
        this.jmsTemplate = new JmsTemplate(connectionFactory);
        this.jmsTemplate.setReceiveTimeout(100);
    }

    public Message receive(String queue) {
        return jmsTemplate.receive(queue);
    }

    public Message receiveSelected(String queue, String correlationId) {
        return jmsTemplate.receiveSelected(queue, "JMSCorrelationID = '" + correlationId + "'");
    }

    public void purge(String queue) {
        while (jmsTemplate.receive(queue) != null) {
            // drain queue
        }
    }
}
