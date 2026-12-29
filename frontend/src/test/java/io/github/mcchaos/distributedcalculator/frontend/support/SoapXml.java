package io.github.mcchaos.distributedcalculator.frontend.support;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

public final class SoapXml {

    public static final String SOAP_ENVELOPE_NAMESPACE = "http://schemas.xmlsoap.org/soap/envelope/";

    private SoapXml() {
    }

    public static Document parse(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    public static String headerText(Document document, String localName) {
        Element envelope = document.getDocumentElement();
        assertEnvelope(envelope);
        Element header = directChild(envelope, SOAP_ENVELOPE_NAMESPACE, "Header");
        if (header == null) {
            return null;
        }
        Element element = directChild(header, CalculationContract.NAMESPACE, localName);
        return element == null ? null : element.getTextContent().trim();
    }

    public static Element bodyElement(Document document, String namespace, String localName) {
        Element envelope = document.getDocumentElement();
        assertEnvelope(envelope);
        Element body = directChild(envelope, SOAP_ENVELOPE_NAMESPACE, "Body");
        if (body == null) {
            return null;
        }
        return directChild(body, namespace, localName);
    }

    public static Map<String, String> childTexts(Element parent, String namespace) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && namespace.equals(element.getNamespaceURI())) {
                fields.put(element.getLocalName(), element.getTextContent());
            }
        }
        return fields;
    }

    private static void assertEnvelope(Element envelope) {
        if (!SOAP_ENVELOPE_NAMESPACE.equals(envelope.getNamespaceURI())
                || !"Envelope".equals(envelope.getLocalName())) {
            throw new AssertionError("expected SOAP 1.1 Envelope but was "
                    + envelope.getNamespaceURI() + ":" + envelope.getLocalName());
        }
    }

    private static Element directChild(Element parent, String namespace, String localName) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element
                    && namespace.equals(element.getNamespaceURI())
                    && localName.equals(element.getLocalName())) {
                return element;
            }
        }
        return null;
    }
}
