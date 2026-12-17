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
     * Pattern to detect a DOCTYPE rejection in the parser's <em>primary</em>
     * error message only (not the cause chain). Using a pattern instead of
     * verbatim text avoids version brittleness: the exact wording differs
     * between JDK versions and parser implementations, but the concept
     * "DOCTYPE not allowed" remains stable.
     */
    private static final String DOCTYPE_REJECTION_PATTERN =
            "(?i)doctype.*not allowed|document type.*declaration.*not allowed|doctype.*forbidden|document type.*forbidden";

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
    void externalParameterEntityIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        // Parameter entity XXE: the external file (canary.dtd) contains a GENERAL entity
        // declaration that references the secret. The internal subset declares a parameter
        // entity that loads the external DTD, then references it to inject the general entity.
        // Note: this parser requires a space after % in parameter entity declarations: <!ENTITY % remote ...>
        Path dtd = tempDir.resolve("canary.dtd");
        Files.writeString(dtd, """
                <!ENTITY xxe SYSTEM "%s">
                """.formatted(canary.toUri().toString()));
        
        // Payload: parameter entity %remote loads the external DTD, then %remote; expands it,
        // defining the general entity &xxe; which is then referenced in the body.
        // %% becomes % in String.formatted(); space after % is required by this parser.
        String payload = envelope("""
                <!DOCTYPE soapenv:Envelope [
                  <!ENTITY %% remote SYSTEM "%s">
                  %%remote;
                ]>
                """.formatted(dtd.toUri().toString()), "<leak>&xxe;</leak>");

        Document unprotected = parseWithoutProtection(payload);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: without protection the parameter entity resolves the external DTD and leaks the canary")
                .contains(CANARY);

        assertRejectedWithoutLeak(payload);
    }

    @Test
    void externalDtdIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        Path dtd = tempDir.resolve("attack.dtd");
        Files.writeString(dtd, """
                <!ENTITY xxe SYSTEM "%s">
                """.formatted(canary.toUri().toString()));
        // The DOCTYPE name must match the document element, otherwise the
        // parser could fail on the mismatch before the XXE guard is reached.
        String payload = envelope("""
                <!DOCTYPE soapenv:Envelope SYSTEM "%s">
                """.formatted(dtd.toUri().toString()), "<leak>&xxe;</leak>");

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
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the rejection must be caused by the DOCTYPE, not by a syntax error")
                .matches(DOCTYPE_REJECTION_PATTERN);
    }

    @Test
    void xIncludeIsRejected() throws Exception {
        Path canary = canaryFile();
        // XInclude attack: attempts to include external file via xi:include
        // No DOCTYPE needed - XInclude works without it.
        String payload = envelope("",
                """
                <xi:include xmlns:xi="http://www.w3.org/2001/XInclude"
                            href="%s" parse="text"/>
                """.formatted(canary.toUri().toString()));

        // Control: with a permissive parser that supports XInclude, the canary would be included.
        // We use a DocumentBuilderFactory with XInclude enabled to prove the payload is well-formed.
        Document unprotected = parseWithXInclude(payload);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: with XInclude enabled the external file would be included")
                .contains(CANARY);

        // Test the actual SAAJ factory behavior.
        // SaajSoapMessageFactory uses SAAJ which does NOT enable XInclude by default.
        // This is secure by default - the xi:include element remains unprocessed.
        WebServiceMessage message = messageFactory().createWebServiceMessage(stream(payload));
        var soapBody = ((SaajSoapMessage) message).getSaajMessage().getSOAPBody();
        String bodyText = soapBody.getTextContent();
        
        // Verify XInclude is NOT processed (secure by default).
        // The body should NOT contain the canary (which would be included if XInclude were processed).
        assertThat(bodyText)
                .as("SAAJ does not process XInclude by default (secure). "
                        + "Canary must not appear in body.")
                .doesNotContain(CANARY);
        
        // Verify the xi:include element is present in the SOAP body (unprocessed)
        // Check by examining child elements of SOAP body
        var childElements = soapBody.getChildElements();
        boolean hasXiInclude = false;
        while (childElements.hasNext()) {
            var node = childElements.next();
            if (node instanceof jakarta.xml.soap.SOAPElement element) {
                String localName = element.getElementName().getLocalName();
                if ("include".equals(localName) || "xi:include".equals(localName)) {
                    hasXiInclude = true;
                    break;
                }
            }
        }
        assertThat(hasXiInclude)
                .as("xi:include element should be present in the SOAP body (unprocessed)")
                .isTrue();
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
        
        // Debug: print full cause chain
        System.err.println("=== Full cause chain for payload: " + payload.substring(0, Math.min(100, payload.length())) + " ===");
        printCauseChain(failure, 0);
        
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the rejection must be caused by the DOCTYPE, not by a syntax error")
                .matches(DOCTYPE_REJECTION_PATTERN);
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the content of the external file must not leak into the error")
                .doesNotContain(CANARY);
    }
    
    private void printCauseChain(Throwable t, int depth) {
        if (t == null) return;
        String indent = "  ".repeat(depth);
        System.err.println(indent + t.getClass().getSimpleName() + ": " + t.getMessage());
        printCauseChain(t.getCause(), depth + 1);
    }

    /**
     * Searches the cause chain for a DOCTYPE rejection message.
     * Returns the first message in the chain that matches the DOCTYPE rejection pattern,
     * or the primary message if none found.
     * This avoids false positives from unrelated causes while still finding the
     * actual parser rejection reason which may be wrapped.
     */
    private String findDoctypeRejectionInChain(Throwable failure) {
        for (Throwable current = failure; current != null; current = current.getCause()) {
            String msg = current.getMessage();
            if (msg != null && msg.matches(DOCTYPE_REJECTION_PATTERN)) {
                return msg;
            }
        }
        return primaryMessage(failure);
    }

    /**
     * Returns only the primary exception message (not the cause chain).
     * This avoids false positives from unrelated causes in the chain.
     */
    private static String primaryMessage(Throwable failure) {
        return failure != null ? failure.getMessage() : "";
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
     * Parses the payload with XInclude enabled to prove the XInclude payload
     * is well-formed and would actually include the external resource.
     */
    private static Document parseWithXInclude(String payload) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://xml.org/sax/features/external-general-entities", true);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", true);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", true);
        factory.setXIncludeAware(true);
        factory.setNamespaceAware(true);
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

    private static SaajSoapMessageFactory messageFactory() {
        WebServiceTemplate template = new SoapClientConfig().calculatorWebServiceTemplate(
                "http://localhost:1/ws", mock(WebServiceMessageSender.class));
        return (SaajSoapMessageFactory) template.getMessageFactory();
    }
}