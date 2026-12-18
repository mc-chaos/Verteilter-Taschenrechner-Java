package io.github.mcchaos.distributedcalculator.backend.ws;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.soap.SoapMessageCreationException;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;

/**
 * Guards the SOAP message factory the server actually uses. The factory is
 * taken from the real {@link WebServiceConfig} Spring context, not built by
 * hand, so the test fails as soon as the production wiring loses the input
 * bound or falls back to the framework default.
 *
 * <p>It covers the upper bound on the message size, the rejection of XML
 * with a DOCTYPE and an external entity (XXE) without leaking the referenced
 * file content into an error message, and a control case proving that an
 * ordinary SOAP 1.1 message is still accepted.</p>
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
     * the context that owns it is still alive.
     */
    private static <T> T withMessageFactory(FactoryAction<T> action) throws Exception {
        try (AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(WebServiceConfig.class)) {
            return action.apply(context.getBean(SaajSoapMessageFactory.class));
        }
    }

    @FunctionalInterface
    private interface FactoryAction<T> {
        T apply(SaajSoapMessageFactory factory) throws Exception;
    }
}
