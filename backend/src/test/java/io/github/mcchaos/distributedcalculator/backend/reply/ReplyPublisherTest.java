package io.github.mcchaos.distributedcalculator.backend.reply;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessageCreator;

class ReplyPublisherTest {

    @TempDir
    Path directory;

    @Test
    void replyCarriesTheMacOverCorrelationIdErrorFlagAndPayload() throws Exception {
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) 0x22);
        Path slots = directory.resolve("jms-hmac-slots.properties");
        Files.writeString(slots, "jms.hmac.next=" + Base64.getEncoder().encodeToString(key) + "\n");
        JmsHmacSigner signer = new JmsHmacSigner(slots.toString());

        JmsTemplate template = mock(JmsTemplate.class);
        Session session = mock(Session.class);
        TextMessage message = mock(TextMessage.class);
        when(session.createTextMessage(anyString())).thenReturn(message);
        ReplyPublisher publisher = new ReplyPublisher(template, signer);

        publisher.publishResult("corr-1", "5");

        ArgumentCaptor<MessageCreator> creator = ArgumentCaptor.forClass(MessageCreator.class);
        verify(template).send(eq(CalculationContract.REPLY_QUEUE), creator.capture());
        creator.getValue().createMessage(session);

        String payload = "<" + CalculationContract.RESPONSE_ELEMENT
                + " xmlns=\"" + CalculationContract.NAMESPACE + "\"><result>5</result></"
                + CalculationContract.RESPONSE_ELEMENT + ">";
        verify(message).setJMSCorrelationID("corr-1");
        verify(message).setBooleanProperty(ReplyPublisher.ERROR_PROPERTY, false);
        verify(message).setStringProperty(
                JmsHmacSigner.MAC_PROPERTY,
                Base64.getEncoder().encodeToString(
                        JmsHmacSigner.hmac(key, JmsHmacSigner.canonical("corr-1", false, payload))));
    }
}
