package io.github.mcchaos.distributedcalculator.frontend.soap;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.transport.WebServiceMessageSender;

/**
 * Guards the SOAP client's message factory against XML external entity (XXE)
 * and DTD processing. The payloads declare a DOCTYPE with an external entity
 * (or an external DTD, or an entity expansion bomb) and point the external
 * reference at a local file whose content must never reach the parser output
 * or an error message.
 */
class SoapClientConfigXxeTest {

    private static final String CANARY = "xxe-secret-9b7f4c1e";

    @TempDir
    Path tempDir;

    @Test
    void externalGeneralEntityIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        String payload = envelope("""
                <!DOCTYPE envelope [<!ENTITY xxe SYSTEM "%s">]>
                """.formatted(canary.toUri()), "<leak>&xxe;</leak>");

        assertRejectedWithoutLeak(payload);
    }

    @Test
    void externalDtdIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        String payload = envelope("""
                <!DOCTYPE envelope SYSTEM "%s">
                """.formatted(canary.toUri()), "<leak>plain</leak>");

        assertRejectedWithoutLeak(payload);
    }

    @Test
    void billionLaughsEntityExpansionIsRejected() {
        String payload = envelope("""
                <!DOCTYPE envelope [
                  <!ENTITY lol "lol">
                  <!ENTITY lol2 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">
                  <!ENTITY lol3 "&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;">
                  <!ENTITY lol4 "&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;">
                ]>
                """, "<leak>&lol4;</leak>");

        assertThatThrownBy(() -> messageFactory().createWebServiceMessage(stream(payload)))
                .as("entity expansion bombs must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
    }

    @Test
    void benignSoapMessageIsAccepted() throws Exception {
        String marker = "benign-marker-42";
        WebServiceMessage message = messageFactory().createWebServiceMessage(
                stream(envelope("", "<data>" + marker + "</data>")));

        assertThat(((SaajSoapMessage) message).getSaajMessage().getSOAPBody().getTextContent())
                .as("control: the factory must parse ordinary messages")
                .contains(marker);
    }

    private void assertRejectedWithoutLeak(String payload) {
        Throwable failure = catchThrowable(() -> messageFactory().createWebServiceMessage(stream(payload)));

        assertThat(failure)
                .as("XML with a DOCTYPE and an external reference must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
        assertThat(messagesOf(failure))
                .as("the content of the external file must not leak into the error")
                .doesNotContain(CANARY);
    }

    private Path canaryFile() throws Exception {
        Path canary = tempDir.resolve("secret.txt");
        Files.writeString(canary, CANARY);
        return canary;
    }

    private static String envelope(String doctype, String body) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                %s<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body>%s</soapenv:Body>
                </soapenv:Envelope>
                """.formatted(doctype, body);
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
