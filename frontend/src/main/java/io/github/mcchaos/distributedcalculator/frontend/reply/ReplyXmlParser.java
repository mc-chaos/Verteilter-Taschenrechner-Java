package io.github.mcchaos.distributedcalculator.frontend.reply;

import io.github.mcchaos.distributedcalculator.contract.CalculationContract;
import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Parses a JMS reply XML with XXE and DTD processing disabled.
 */
@Component
public class ReplyXmlParser {

    private static final int MAX_XML_LENGTH = 1_048_576;

    public record Reply(String result, String errorCode) {
    }

    public Reply parse(String xml) {
        if (xml == null || xml.isBlank() || xml.length() > MAX_XML_LENGTH) {
            return null;
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

            Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
            Element root = document.getDocumentElement();
            if (root == null
                    || !CalculationContract.NAMESPACE.equals(root.getNamespaceURI())
                    || !CalculationContract.RESPONSE_ELEMENT.equals(root.getLocalName())) {
                return null;
            }
            String result = null;
            String errorCode = null;
            for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (!(node instanceof Element element)
                        || !CalculationContract.NAMESPACE.equals(element.getNamespaceURI())) {
                    continue;
                }
                if ("result".equals(element.getLocalName())) {
                    result = element.getTextContent();
                } else if ("errorCode".equals(element.getLocalName())) {
                    errorCode = element.getTextContent();
                }
            }
            if (errorCode != null && !errorCode.isBlank()) {
                return new Reply(null, errorCode);
            }
            if (result != null) {
                return new Reply(result, null);
            }
            return null;
        } catch (Exception ex) {
            return null;
        }
    }
}
