package io.github.mcchaos.distributedcalculator.frontend.support;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import jakarta.jms.TextMessage;
import org.springframework.jms.core.JmsTemplate;

public final class JmsReplies {

    private JmsReplies() {
    }

    public static void publishResult(JmsTemplate jmsTemplate, String correlationId,
            String result, long ttlMillis) {
        publish(jmsTemplate, correlationId, responseXml(result, null), false, ttlMillis);
    }

    public static void publishError(JmsTemplate jmsTemplate, String correlationId,
            String errorCode, long ttlMillis) {
        publish(jmsTemplate, correlationId, responseXml(null, errorCode), true, ttlMillis);
    }

    private static void publish(JmsTemplate jmsTemplate, String correlationId,
            String xml, boolean error, long ttlMillis) {
        jmsTemplate.send(CalculationContract.REPLY_QUEUE, session -> {
            TextMessage message = session.createTextMessage(xml);
            message.setJMSCorrelationID(correlationId);
            message.setBooleanProperty(CalculationContract.ERROR_FLAG_PROPERTY, error);
            if (ttlMillis > 0) {
                message.setJMSExpiration(System.currentTimeMillis() + ttlMillis);
            }
            return message;
        });
    }

    private static String responseXml(String result, String errorCode) {
        StringBuilder xml = new StringBuilder();
        xml.append("<cal:").append(CalculationContract.RESPONSE_ELEMENT)
                .append(" xmlns:cal=\"").append(CalculationContract.NAMESPACE).append("\">");
        if (result != null) {
            xml.append("<cal:result>").append(escape(result)).append("</cal:result>");
        }
        if (errorCode != null) {
            xml.append("<cal:errorCode>").append(escape(errorCode)).append("</cal:errorCode>");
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
