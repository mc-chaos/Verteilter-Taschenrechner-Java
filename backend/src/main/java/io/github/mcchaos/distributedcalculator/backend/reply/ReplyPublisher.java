package io.github.mcchaos.distributedcalculator.backend.reply;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import jakarta.jms.TextMessage;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes the XML reply for a calculation to the shared reply queue.
 */
@Component
public class ReplyPublisher {

    private final JmsTemplate jmsTemplate;

    public ReplyPublisher(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    public void publishResult(String correlationId, String result) {
        publish(correlationId, new CalculationResponse(result, null), false);
    }

    public void publishError(String correlationId, String errorCode) {
        publish(correlationId, new CalculationResponse(null, errorCode), true);
    }

    private void publish(String correlationId, CalculationResponse response, boolean error) {
        String xml = toXml(response);
        jmsTemplate.send(CalculationContract.REPLY_QUEUE, session -> {
            TextMessage message = session.createTextMessage(xml);
            message.setJMSCorrelationID(correlationId);
            message.setBooleanProperty(CalculationContract.ERROR_FLAG_PROPERTY, error);
            return message;
        });
    }

    private static String toXml(CalculationResponse response) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cal:").append(CalculationContract.RESPONSE_ELEMENT)
                .append(" xmlns:cal=\"").append(CalculationContract.NAMESPACE).append("\">");
        if (response.getResult() != null) {
            xml.append("<cal:result>").append(escape(response.getResult())).append("</cal:result>");
        }
        if (response.getErrorCode() != null) {
            xml.append("<cal:errorCode>").append(escape(response.getErrorCode()))
                    .append("</cal:errorCode>");
        }
        xml.append("</cal:").append(CalculationContract.RESPONSE_ELEMENT).append(">");
        return xml.toString();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
