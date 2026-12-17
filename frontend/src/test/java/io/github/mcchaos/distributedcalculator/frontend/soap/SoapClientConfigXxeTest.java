package io.github.mcchaos.distributedcalculator.frontend.soap;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.XMLEventReader;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.events.EntityReference;
import javax.xml.stream.events.XMLEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.transport.WebServiceMessageSender;
import org.w3c.dom.Document;

/**
 * Guards the SOAP client's message factory against XML external entity (XXE)
 * and DTD processing. The payloads declare a DOCTYPE with an external entity
 * (or an external DTD, or an entity expansion bomb) and point the external
 * reference at a local file whose content must never reach the parser output
 * or an error message.
 *
 * <p>Every rejection case is paired with an unprotected control: a permissive
 * parser must actually resolve the canary (or see the bomb's entity
 * reference). That way the guard test fails for the right reason instead of
 * passing on a payload that is broken anyway.</p>
 */
class SoapClientConfigXxeTest {

    private static final String CANARY = "xxe-secret-9b7f4c1e";

    /**
     * Pattern to detect a DOCTYPE rejection in the parser's error message.
     * Using a pattern instead of verbatim text avoids version brittleness:
     * the exact wording differs between JDK versions and parser implementations,
     * but the concept "DOCTYPE not allowed" remains stable.
     * The (?s) flag enables DOTALL mode so . matches newlines in the cause chain.
     * The pattern matches the entire cause chain (String.matches semantics).
     */
    private static final String DOCTYPE_REJECTION_PATTERN = "(?si).*doctype.*not allowed.*|.*document type.*declaration.*not allowed.*|.*doctype.*forbidden.*|.*document type.*forbidden.*";

    @TempDir
    Path tempDir;

    @Test
    void externalGeneralEntityIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        // DOCTYPE name must match the document element (soapenv:Envelope), otherwise
        // the parser can fail on the mismatch before the XXE guard is reached.
        String payload = envelope("""
                <!DOCTYPE soapenv:Envelope [<!ENTITY xxe SYSTEM "%s">]>
                """.formatted(canary.toUri()), "<leak>&xxe;</leak>");

        Document unprotected = parseWithoutProtection(payload);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: without protection the internal DTD resolves the entity to the canary")
                .contains(CANARY);

        assertRejectedWithoutLeak(payload);
    }

    @Test
    void externalDtdIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        Path dtd = tempDir.resolve("attack.dtd");
        Files.writeString(dtd, """
                <!ENTITY xxe SYSTEM "%s">
                """.formatted(canary.toUri()));
        // The DOCTYPE name must match the document element, otherwise the
        // parser could fail on the mismatch before the XXE guard is reached.
        String payload = envelope("""
                <!DOCTYPE soapenv:Envelope SYSTEM "%s">
                """.formatted(dtd.toUri()), "<leak>&xxe;</leak>");

        Document unprotected = parseWithoutProtection(payload);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: without protection the external DTD resolves the entity to the canary")
                .contains(CANARY);

        assertRejectedWithoutLeak(payload);
    }

    @Test
    void billionLaughsEntityExpansionIsRejected() throws Exception {
        // Ten levels with ten references each expand to 3 * 10^9 characters
        // (about 3 GB) while the payload itself stays a few hundred bytes.
        String payload = envelope("""
                <!DOCTYPE soapenv:Envelope [
                  <!ENTITY lol "lol">
                  <!ENTITY lol2 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">
                  <!ENTITY lol3 "&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;">
                  <!ENTITY lol4 "&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;">
                  <!ENTITY lol5 "&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;">
                  <!ENTITY lol6 "&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;">
                  <!ENTITY lol7 "&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;">
                  <!ENTITY lol8 "&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;">
                  <!ENTITY lol9 "&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;">
                  <!ENTITY lol10 "&lol9;&lol9;&lol9;&lol9;&lol9;&lol9;&lol9;&lol9;&lol9;&lol9;">
                ]>
                """, "<leak>&lol10;</leak>");

        assertThat(declaresEntityReference(payload, "lol10"))
                .as("control: the bomb's DTD is valid and its entity is referenced in the body")
                .isTrue();

        Throwable failure = catchThrowable(() -> messageFactory().createWebServiceMessage(stream(payload)));

        assertThat(failure)
                .as("entity expansion bombs must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
        assertThat(messagesOf(failure))
                .as("the rejection must be caused by the DOCTYPE, not by a syntax error")
                .matches(DOCTYPE_REJECTION_PATTERN);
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
                .as("the rejection must be caused by the DOCTYPE, not by a syntax error")
                .matches(DOCTYPE_REJECTION_PATTERN);
        assertThat(messagesOf(failure))
                .as("the content of the external file must not leak into the error")
                .doesNotContain(CANARY);
    }

    /**
     * Parses the payload with the entity features switched on. Only used to
     * prove the attack payload is well formed: this parser is the opposite
     * of the hardened one under test.
     */
    private static Document parseWithoutProtection(String payload) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://xml.org/sax/features/external-general-entities", true);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", true);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", true);
        factory.setExpandEntityReferences(true);
        return factory.newDocumentBuilder().parse(stream(payload));
    }

    /**
     * Reads the payload with entity replacement disabled, so the bomb is not
     * expanded, and reports whether the body references the given entity.
     * Proves the DTD parsed and the entity is defined without risking the
     * multi-gigabyte expansion.
     */
    private static boolean declaresEntityReference(String payload, String name) throws Exception {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, true);
        factory.setProperty(XMLInputFactory.IS_REPLACING_ENTITY_REFERENCES, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        XMLEventReader reader = factory.createXMLEventReader(stream(payload));
        try {
            while (reader.hasNext()) {
                XMLEvent event = reader.nextEvent();
                if (event.isEntityReference() && name.equals(((EntityReference) event).getName())) {
                    return true;
                }
            }
        } finally {
            reader.close();
        }
        return false;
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
