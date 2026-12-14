package io.github.mcchaos.distributedcalculator.backend.reply;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import jakarta.jms.TextMessage;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes the result or a generic error code to the shared reply queue.
 *
 * <p>The correlation ID becomes the JMS correlation ID so the frontend can
 * select its reply. Business errors use the same channel; they never become
 * SOAP faults.</p>
 */
@Component
public class ReplyPublisher {

    /** JMS property marking an error reply. */
    public static final String ERROR_PROPERTY = "error";

    private final JmsTemplate jmsTemplate;
    private final JmsHmacSigner signer;

    public ReplyPublisher(JmsTemplate jmsTemplate, JmsHmacSigner signer) {
        this.jmsTemplate = jmsTemplate;
        this.signer = signer;
    }

    public void publishResult(String correlationId, String result) {
        publish(correlationId, new CalculationResponse(result, null));
    }

    public void publishError(String correlationId, String errorCode) {
        publish(correlationId, new CalculationResponse(null, errorCode));
    }

    private void publish(String correlationId, CalculationResponse response) {
        String payload = toXml(response);
        boolean error = response.errorCode() != null;
        String mac = signer.sign(correlationId, error, payload);
        jmsTemplate.send(CalculationContract.REPLY_QUEUE, session -> {
            TextMessage message = session.createTextMessage(payload);
            message.setJMSCorrelationID(correlationId);
            message.setBooleanProperty(ERROR_PROPERTY, error);
            message.setStringProperty(JmsHmacSigner.MAC_PROPERTY, mac);
            return message;
        });
    }

    private static String toXml(CalculationResponse response) {
        StringBuilder xml = new StringBuilder()
                .append('<').append(CalculationContract.RESPONSE_ELEMENT)
                .append(" xmlns=\"").append(CalculationContract.NAMESPACE).append("\">");
        if (response.result() != null) {
            xml.append("<result>").append(escape(response.result())).append("</result>");
        }
        if (response.errorCode() != null) {
            xml.append("<errorCode>").append(escape(response.errorCode())).append("</errorCode>");
        }
        return xml.append("</").append(CalculationContract.RESPONSE_ELEMENT).append('>').toString();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
