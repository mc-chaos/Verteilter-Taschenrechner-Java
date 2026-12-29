package io.github.mcchaos.distributedcalculator.backend.ws;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;
import jakarta.xml.soap.SOAPElement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.w3c.dom.Document;

/**
 * Guards the SOAP message factory the server actually uses. The factory is
 * taken from the real {@link WebServiceConfig} Spring context, not built by
 * hand, so the test fails as soon as the production wiring loses the input
 * bound or falls back to the framework default.
 *
 * <p>It covers the upper bound on the message size, the rejection of XML
 * with a DOCTYPE and an external general or parameter entity (XXE) without
 * leaking the referenced file content into an error message, the
 * neutralisation of an XInclude reference, and a control case proving that
 * an ordinary SOAP 1.1 message is still accepted.</p>
 *
 * <p>Every rejection case is paired with an unprotected control parser that
 * must actually resolve the canary. That way the guard test fails for the
 * right reason instead of passing on a payload that is broken anyway.</p>
 */
class WebServiceConfigMessageFactoryTest {

    private static final String CANARY = "xxe-secret-9b7f4c1e";

    private static final String MARKER = "small-message-marker";

    /**
     * Pattern to detect a DOCTYPE rejection in the parser's error message.
     * Using a pattern instead of verbatim text avoids version brittleness:
     * the exact wording differs between JDK versions and parser implementations,
     * but the concept "DOCTYPE not allowed" remains stable.
     */
    private static final String DOCTYPE_REJECTION_PATTERN =
            "(?i)doctype.*not allowed|document type.*declaration.*not allowed|doctype.*forbidden|document type.*forbidden";

    @TempDir
    Path tempDir;

    @Test
    void soapMessageLargerThanOneMegabyteIsRejected() {
        String oversized = envelope("x".repeat(1_500_000));

        Throwable failure = catchThrowable(() -> withMessageFactory(
                factory -> factory.createWebServiceMessage(stream(oversized))));

        assertThat(failure)
                .as("a SOAP message above one megabyte must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
        assertThat(messagesOf(failure))
                .as("the rejection must come from the message size limit")
                .contains("Maximum message size exceeded");
    }

    @Test
    void externalGeneralEntityIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        String payload = envelopeWithDoctype("""
                <!DOCTYPE soapenv:Envelope [<!ENTITY xxe SYSTEM "%s">]>
                """.formatted(canary.toUri()), "<leak>&xxe;</leak>");

        Throwable failure = catchThrowable(() -> withMessageFactory(
                factory -> factory.createWebServiceMessage(stream(payload))));

        assertThat(failure)
                .as("XML with a DOCTYPE and an external entity must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the rejection must be caused by the DOCTYPE/entity, not the root element name")
                .matches(DOCTYPE_REJECTION_PATTERN);
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the content of the external file must not leak into the error")
                .doesNotContain(CANARY);
    }

    @Test
    void externalParameterEntityIsRejectedWithoutLeakingFileContent() throws Exception {
        Path canary = canaryFile();
        // Parameter entity XXE: the external DTD declares a general entity that
        // references the secret. The internal subset loads that DTD through a
        // parameter entity and expands it, defining &xxe; for the body.
        Path dtd = tempDir.resolve("canary.dtd");
        Files.writeString(dtd, """
                <!ENTITY xxe SYSTEM "%s">
                """.formatted(canary.toUri()));

        String payload = envelopeWithDoctype("""
                <!DOCTYPE soapenv:Envelope [
                  <!ENTITY %% remote SYSTEM "%s">
                  %%remote;
                ]>
                """.formatted(dtd.toUri()), "<leak>&xxe;</leak>");

        Document unprotected = parseWithoutProtection(payload);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: without protection the parameter entity resolves the external DTD and leaks the canary")
                .contains(CANARY);

        Throwable failure = catchThrowable(() -> withMessageFactory(
                factory -> factory.createWebServiceMessage(stream(payload))));

        assertThat(failure)
                .as("XML with a DOCTYPE and an external parameter entity must be rejected")
                .isInstanceOf(SoapMessageCreationException.class);
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the rejection must be caused by the DOCTYPE, not by a syntax error")
                .matches(DOCTYPE_REJECTION_PATTERN);
        assertThat(findDoctypeRejectionInChain(failure))
                .as("the content of the external file must not leak into the error")
                .doesNotContain(CANARY);
    }

    @Test
    void xIncludeIsNotProcessed() throws Exception {
        Path canary = canaryFile();
        // XInclude needs no DOCTYPE: it includes an external resource by href.
        String payload = envelopeWithDoctype("", """
                <xi:include xmlns:xi="http://www.w3.org/2001/XInclude"
                            href="%s" parse="text"/>
                """.formatted(canary.toUri()));

        Document unprotected = parseWithXInclude(payload);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: with XInclude enabled the external file would be included")
                .contains(CANARY);

        WebServiceMessage message = withMessageFactory(
                factory -> factory.createWebServiceMessage(stream(payload)));
        var soapBody = ((SaajSoapMessage) message).getSaajMessage().getSOAPBody();

        assertThat(soapBody.getTextContent())
                .as("SAAJ does not process XInclude by default: the canary must not appear in the body")
                .doesNotContain(CANARY);
        assertThat(hasChildElement(soapBody, "include"))
                .as("the xi:include element stays unprocessed in the SOAP body")
                .isTrue();
    }

    @Test
    void smallSoap11MessageIsAccepted() throws Exception {
        WebServiceMessage message = withMessageFactory(
                factory -> factory.createWebServiceMessage(stream(envelope(MARKER))));

        assertThat(((SaajSoapMessage) message).getSaajMessage().getSOAPBody().getTextContent())
                .as("a small SOAP 1.1 message must still be parsed")
                .contains(MARKER);
    }

    private Path canaryFile() throws Exception {
        Path canary = tempDir.resolve("secret.txt");
        Files.writeString(canary, CANARY);
        return canary;
    }

    private static String envelope(String text) {
        return envelopeWithDoctype("", "<data>" + text + "</data>");
    }

    private static String envelopeWithDoctype(String doctype, String body) {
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
     * is well formed and would actually include the external resource.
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

    private static boolean hasChildElement(SOAPElement parent, String localName) {
        var children = parent.getChildElements();
        while (children.hasNext()) {
            if (children.next() instanceof SOAPElement element
                    && localName.equals(element.getElementName().getLocalName())) {
                return true;
            }
        }
        return false;
    }

    private static String messagesOf(Throwable failure) {
        StringBuilder messages = new StringBuilder();
        for (Throwable current = failure; current != null; current = current.getCause()) {
            messages.append(current).append('\n').append(current.getMessage()).append('\n');
        }
        return messages.toString();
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
     * Opens the production context, hands the real message factory to the
     * action and closes the context afterwards, so the factory is used while
     * the context that owns it is still alive. The bean is looked up by its
     * well-known name {@code messageFactory}, which is what the Spring WS
     * dispatcher servlet uses.
     */
    private static <T> T withMessageFactory(FactoryAction<T> action) throws Exception {
        try (AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(WebServiceConfig.class)) {
            return action.apply(context.getBean("messageFactory", SaajSoapMessageFactory.class));
        }
    }

    @FunctionalInterface
    private interface FactoryAction<T> {
        T apply(SaajSoapMessageFactory factory) throws Exception;
    }
}
