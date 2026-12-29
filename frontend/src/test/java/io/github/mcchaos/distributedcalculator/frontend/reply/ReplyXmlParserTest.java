package io.github.mcchaos.distributedcalculator.frontend.reply;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;

/**
 * Guards the JMS reply XML parser against malformed input, XML attacks and
 * oversized replies. Rejection cases must return {@code null} without reading
 * referenced files.
 */
class ReplyXmlParserTest {

    private static final String NAMESPACE = "urn:mcchaos:calculator";
    private static final String CANARY = "xxe-secret-9b7f4c1e";
    private static final int ONE_MEGABYTE = 1024 * 1024;

    private final ReplyXmlParser parser = new ReplyXmlParser();

    @TempDir
    Path tempDir;

    @Test
    void smallValidResultReplyIsParsed() {
        String xml = "<calculationResponse xmlns=\"" + NAMESPACE + "\">"
                + "<result>5</result></calculationResponse>";

        ReplyXmlParser.Reply reply = parser.parse(xml);

        assertThat(reply).isNotNull();
        assertThat(reply.result()).isEqualTo("5");
        assertThat(reply.errorCode()).isNull();
    }

    @Test
    void smallValidErrorCodeReplyIsParsed() {
        String xml = "<calculationResponse xmlns=\"" + NAMESPACE + "\">"
                + "<errorCode>DIVISION_BY_ZERO</errorCode></calculationResponse>";

        ReplyXmlParser.Reply reply = parser.parse(xml);

        assertThat(reply).isNotNull();
        assertThat(reply.result()).isNull();
        assertThat(reply.errorCode()).isEqualTo("DIVISION_BY_ZERO");
    }

    @Test
    void malformedXmlReturnsNull() {
        assertThat(parser.parse("<broken")).isNull();
    }

    @Test
    void externalGeneralEntityIsRejectedWithoutReadingTheFile() throws Exception {
        Path canary = canaryFile();
        String xml = """
                <!DOCTYPE calculationResponse [
                  <!ENTITY xxe SYSTEM "%s">
                ]>
                <calculationResponse xmlns="urn:mcchaos:calculator">
                  <result>&xxe;</result>
                </calculationResponse>
                """.formatted(canary.toUri());

        Document unprotected = parseWithoutProtection(xml);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: an unprotected parser would resolve the external entity")
                .contains(CANARY);

        assertThat(parser.parse(xml))
                .as("DOCTYPE with an external general entity must be rejected")
                .isNull();
    }

    @Test
    void externalParameterEntityIsRejectedWithoutReadingTheFile() throws Exception {
        Path canary = canaryFile();
        Path dtd = tempDir.resolve("canary.dtd");
        Files.writeString(dtd, "<!ENTITY xxe SYSTEM \"" + canary.toUri() + "\">\n");
        String xml = """
                <!DOCTYPE calculationResponse [
                  <!ENTITY %% remote SYSTEM "%s">
                  %%remote;
                ]>
                <calculationResponse xmlns="urn:mcchaos:calculator">
                  <result>&xxe;</result>
                </calculationResponse>
                """.formatted(dtd.toUri());

        Document unprotected = parseWithoutProtection(xml);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: an unprotected parser would resolve the parameter entity")
                .contains(CANARY);

        assertThat(parser.parse(xml))
                .as("DOCTYPE with an external parameter entity must be rejected")
                .isNull();
    }

    @Test
    void externalDtdIsRejectedWithoutReadingTheFile() throws Exception {
        Path canary = canaryFile();
        Path dtd = tempDir.resolve("external.dtd");
        Files.writeString(dtd, "<!ENTITY xxe SYSTEM \"" + canary.toUri() + "\">\n");
        String xml = """
                <!DOCTYPE calculationResponse SYSTEM "%s">
                <calculationResponse xmlns="urn:mcchaos:calculator">
                  <result>&xxe;</result>
                </calculationResponse>
                """.formatted(dtd.toUri());

        Document unprotected = parseWithoutProtection(xml);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: an unprotected parser would load the external DTD")
                .contains(CANARY);

        assertThat(parser.parse(xml))
                .as("an external DTD must be rejected")
                .isNull();
    }

    @Test
    void xIncludeIsNotProcessed() throws Exception {
        Path included = tempDir.resolve("included.xml");
        Files.writeString(included,
                "<result xmlns=\"" + NAMESPACE + "\">" + CANARY + "</result>");
        String xml = "<calculationResponse xmlns=\"" + NAMESPACE + "\">"
                + "<xi:include xmlns:xi=\"http://www.w3.org/2001/XInclude\" href=\""
                + included.toUri() + "\" parse=\"xml\"/>"
                + "</calculationResponse>";

        Document unprotected = parseWithXInclude(xml);
        assertThat(unprotected.getDocumentElement().getTextContent())
                .as("control: with XInclude enabled the external resource is included")
                .contains(CANARY);

        assertThat(parser.parse(xml))
                .as("XInclude must not be processed")
                .isNull();
    }

    @Test
    void billionLaughsIsRejected() {
        String xml = """
                <!DOCTYPE calculationResponse [
                  <!ENTITY lol "lol">
                  <!ENTITY lol1 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">
                  <!ENTITY lol2 "&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;">
                  <!ENTITY lol3 "&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;">
                  <!ENTITY lol4 "&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;">
                  <!ENTITY lol5 "&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;">
                ]>
                <calculationResponse xmlns="urn:mcchaos:calculator">
                  <result>&lol5;</result>
                </calculationResponse>
                """;

        assertThat(parser.parse(xml))
                .as("billion laughs must be rejected")
                .isNull();
    }

    @Test
    void replyLargerThanOneMegabyteIsRejectedBeforeParsing() {
        String open = "<calculationResponse xmlns=\"" + NAMESPACE + "\"><result>";
        String close = "</result></calculationResponse>";
        String xml = open
                + "x".repeat(ONE_MEGABYTE + 1 - open.length() - close.length())
                + close;
        assertThat(xml.length()).isEqualTo(ONE_MEGABYTE + 1);

        assertThat(parser.parse(xml))
                .as("a reply text above one megabyte must be rejected")
                .isNull();
    }

    private Path canaryFile() throws Exception {
        Path canary = tempDir.resolve("secret.txt");
        Files.writeString(canary, CANARY);
        return canary;
    }

    private static Document parseWithoutProtection(String payload) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://xml.org/sax/features/external-general-entities", true);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", true);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", true);
        factory.setExpandEntityReferences(true);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(payload.getBytes(UTF_8)));
    }

    private static Document parseWithXInclude(String payload) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://xml.org/sax/features/external-general-entities", true);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", true);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", true);
        factory.setXIncludeAware(true);
        factory.setNamespaceAware(true);
        factory.setExpandEntityReferences(true);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(payload.getBytes(UTF_8)));
    }
}
