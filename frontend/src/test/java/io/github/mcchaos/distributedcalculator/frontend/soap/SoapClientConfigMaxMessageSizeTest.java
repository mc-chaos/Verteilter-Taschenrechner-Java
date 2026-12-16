package io.github.mcchaos.distributedcalculator.frontend.soap;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.transport.WebServiceMessageSender;

/**
 * Guards the upper bound the SOAP message factory puts on the size of an
 * incoming message. A message above one megabyte must be refused, an ordinary
 * small message must still be parsed.
 */
class SoapClientConfigMaxMessageSizeTest {

    private static final String MARKER = "small-message-marker";

    @Test
    void soapMessageLargerThanOneMegabyteIsRejected() {
        String oversized = envelope("x".repeat(1_500_000));

        Throwable failure = catchThrowable(
                () -> messageFactory().createWebServiceMessage(stream(oversized)));

        assertThat(failure)
                .as("a SOAP message above one megabyte must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
        assertThat(messagesOf(failure))
                .as("the rejection must come from the message size limit")
                .contains("Maximum message size exceeded");
    }

    @Test
    void smallSoapMessageIsAccepted() throws Exception {
        WebServiceMessage message = messageFactory().createWebServiceMessage(stream(envelope(MARKER)));

        assertThat(((SaajSoapMessage) message).getSaajMessage().getSOAPBody().getTextContent())
                .as("a small SOAP message must still be parsed")
                .contains(MARKER);
    }

    private static String envelope(String text) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body><data>%s</data></soapenv:Body>
                </soapenv:Envelope>
                """.formatted(text);
    }

    private static InputStream stream(String xml) {
        return new ByteArrayInputStream(xml.getBytes(UTF_8));
    }

    private static String messagesOf(Throwable failure) {
        StringBuilder messages = new StringBuilder();
        for (Throwable current = failure; current != null; current = current.getCause()) {
            messages.append(current).append('\n').append(current.getMessage()).append('\n');
        }
        return messages.toString();
    }

    private static SaajSoapMessageFactory messageFactory() {
        WebServiceTemplate template = new SoapClientConfig().calculatorWebServiceTemplate(
                "http://localhost:1/ws", mock(WebServiceMessageSender.class));
        return (SaajSoapMessageFactory) template.getMessageFactory();
    }
}
