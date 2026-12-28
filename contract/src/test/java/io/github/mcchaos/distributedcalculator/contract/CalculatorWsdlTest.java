package io.github.mcchaos.distributedcalculator.contract;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.xml.namespace.QName;
import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import static org.assertj.core.api.Assertions.assertThat;

class CalculatorWsdlTest {

    private static final String WSDL_NS = "http://schemas.xmlsoap.org/wsdl/";
    private static final String SOAP_NS = "http://schemas.xmlsoap.org/wsdl/soap/";
    private static final String XSD_NS = "http://www.w3.org/2001/XMLSchema";
    private static final String TARGET_NAMESPACE = "urn:mcchaos:calculator";

    @Test
    void definitionsTargetTheCalculatorNamespace() throws Exception {
        Document wsdl = loadWsdl();
        Element definitions = wsdl.getDocumentElement();

        assertThat(definitions.getNamespaceURI()).isEqualTo(WSDL_NS);
        assertThat(definitions.getLocalName()).isEqualTo("definitions");
        assertThat(definitions.getAttribute("targetNamespace")).isEqualTo(TARGET_NAMESPACE);
    }

    @Test
    void portTypeDeclaresOneWayCalculateOperation() throws Exception {
        Document wsdl = loadWsdl();

        Element operation = findPortTypeOperation(wsdl, "calculate");

        assertThat(operation).as("WSDL portType operation calculate").isNotNull();
        assertThat(directChildren(operation, WSDL_NS, "input"))
                .as("calculate input element")
                .hasSize(1);
        assertThat(directChildren(operation, WSDL_NS, "output"))
                .as("calculate output element (must be absent for a one-way operation)")
                .isEmpty();
    }

    @Test
    void operationInputReferencesCalculationRequestElement() throws Exception {
        Document wsdl = loadWsdl();
        Element operation = findPortTypeOperation(wsdl, "calculate");

        assertThat(operation).as("WSDL portType operation calculate").isNotNull();

        List<Element> inputs = directChildren(operation, WSDL_NS, "input");
        assertThat(inputs).as("calculate input element").hasSize(1);

        QName messageQName = resolveQName(inputs.get(0), inputs.get(0).getAttribute("message"));
        Element message = findWsdlMessage(wsdl, messageQName);

        assertThat(message).as("input message %s", messageQName).isNotNull();
        assertThat(partElementQNames(message))
                .as("elements referenced by message parts")
                .contains(new QName(TARGET_NAMESPACE, "calculationRequest"));
    }

    @Test
    void schemaDeclaresCalculationRequestWithOperandsAndOperator() throws Exception {
        Document wsdl = loadWsdl();

        List<Element> requestElements = globalSchemaElements(wsdl, "calculationRequest");

        assertThat(requestElements)
                .as("schema elements named calculationRequest in namespace %s", TARGET_NAMESPACE)
                .hasSize(1);
        assertThat(requestFieldNames(wsdl, requestElements.get(0)))
                .as("fields of calculationRequest")
                .containsExactlyInAnyOrder("a", "b", "operator");
    }

    @Test
    void schemaDeclaresCorrelationIdHeaderElement() throws Exception {
        Document wsdl = loadWsdl();

        List<Element> headerElements = globalSchemaElements(wsdl, "correlationId");

        assertThat(headerElements)
                .as("schema elements named correlationId in namespace %s", TARGET_NAMESPACE)
                .hasSize(1);
    }

    @Test
    void bindingDeclaresCorrelationIdSoapHeader() throws Exception {
        Document wsdl = loadWsdl();
        List<Element> bindingOperations = findBindingOperations(wsdl, "calculate");

        assertThat(bindingOperations).as("binding operation calculate").isNotEmpty();

        boolean correlationHeaderFound = false;
        for (Element bindingOperation : bindingOperations) {
            assertThat(directChildren(bindingOperation, WSDL_NS, "output"))
                    .as("binding output element (must be absent for a one-way operation)")
                    .isEmpty();

            for (Element input : directChildren(bindingOperation, WSDL_NS, "input")) {
                for (Element header : directChildren(input, SOAP_NS, "header")) {
                    if (referencesCorrelationIdElement(wsdl, header)) {
                        correlationHeaderFound = true;
                    }
                }
            }
        }

        assertThat(correlationHeaderFound)
                .as("binding declares a SOAP header referencing element %s in namespace %s",
                        "correlationId", TARGET_NAMESPACE)
                .isTrue();
    }

    private Document loadWsdl() throws Exception {
        try (InputStream stream = getClass().getResourceAsStream("/ws/calculator.wsdl")) {
            assertThat(stream).as("WSDL resource /ws/calculator.wsdl on the classpath").isNotNull();

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(stream);
        }
    }

    private Element findPortTypeOperation(Document wsdl, String operationName) {
        NodeList portTypes = wsdl.getElementsByTagNameNS(WSDL_NS, "portType");
        for (int i = 0; i < portTypes.getLength(); i++) {
            Element portType = (Element) portTypes.item(i);
            for (Element operation : directChildren(portType, WSDL_NS, "operation")) {
                if (operationName.equals(operation.getAttribute("name"))) {
                    return operation;
                }
            }
        }
        return null;
    }

    private List<Element> findBindingOperations(Document wsdl, String operationName) {
        List<Element> result = new ArrayList<>();
        NodeList bindings = wsdl.getElementsByTagNameNS(WSDL_NS, "binding");
        for (int i = 0; i < bindings.getLength(); i++) {
            Element binding = (Element) bindings.item(i);
            for (Element operation : directChildren(binding, WSDL_NS, "operation")) {
                if (operationName.equals(operation.getAttribute("name"))) {
                    result.add(operation);
                }
            }
        }
        return result;
    }

    private List<Element> globalSchemaElements(Document wsdl, String elementName) {
        List<Element> result = new ArrayList<>();
        NodeList schemas = wsdl.getElementsByTagNameNS(XSD_NS, "schema");
        for (int i = 0; i < schemas.getLength(); i++) {
            Element schema = (Element) schemas.item(i);
            if (!TARGET_NAMESPACE.equals(schema.getAttribute("targetNamespace"))) {
                continue;
            }
            for (Element element : directChildren(schema, XSD_NS, "element")) {
                if (elementName.equals(element.getAttribute("name"))) {
                    result.add(element);
                }
            }
        }
        return result;
    }

    private List<String> requestFieldNames(Document wsdl, Element requestElement) {
        Element complexType = null;

        List<Element> inlineTypes = directChildren(requestElement, XSD_NS, "complexType");
        if (!inlineTypes.isEmpty()) {
            complexType = inlineTypes.get(0);
        } else if (!requestElement.getAttribute("type").isBlank()) {
            complexType = findNamedComplexType(wsdl, resolveQName(requestElement, requestElement.getAttribute("type")));
        }

        assertThat(complexType).as("complexType of calculationRequest").isNotNull();

        List<String> names = new ArrayList<>();
        collectFieldElementNames(complexType, names);
        return names;
    }

    private Element findNamedComplexType(Document wsdl, QName typeName) {
        if (!TARGET_NAMESPACE.equals(typeName.getNamespaceURI())) {
            return null;
        }
        NodeList complexTypes = wsdl.getElementsByTagNameNS(XSD_NS, "complexType");
        for (int i = 0; i < complexTypes.getLength(); i++) {
            Element complexType = (Element) complexTypes.item(i);
            if (typeName.getLocalPart().equals(complexType.getAttribute("name"))) {
                return complexType;
            }
        }
        return null;
    }

    private void collectFieldElementNames(Element container, List<String> names) {
        for (Element child : directChildren(container, XSD_NS, "sequence")) {
            collectFieldElementNames(child, names);
        }
        for (Element child : directChildren(container, XSD_NS, "all")) {
            collectFieldElementNames(child, names);
        }
        for (Element child : directChildren(container, XSD_NS, "choice")) {
            collectFieldElementNames(child, names);
        }
        for (Element element : directChildren(container, XSD_NS, "element")) {
            String name = element.getAttribute("name");
            assertThat(name).as("schema element name").isNotBlank();
            names.add(name);
        }
    }

    private boolean referencesCorrelationIdElement(Document wsdl, Element header) {
        String messageAttribute = header.getAttribute("message");
        if (messageAttribute.isBlank()) {
            return false;
        }

        QName messageQName = resolveQName(header, messageAttribute);
        Element message = findWsdlMessage(wsdl, messageQName);
        assertThat(message).as("SOAP header message %s", messageQName).isNotNull();

        String partName = header.getAttribute("part");
        for (Element part : directChildren(message, WSDL_NS, "part")) {
            if (!partName.isBlank() && !partName.equals(part.getAttribute("name"))) {
                continue;
            }
            String elementAttribute = part.getAttribute("element");
            if (elementAttribute.isBlank()) {
                continue;
            }
            QName elementQName = resolveQName(part, elementAttribute);
            if (new QName(TARGET_NAMESPACE, "correlationId").equals(elementQName)) {
                return true;
            }
        }
        return false;
    }

    private Element findWsdlMessage(Document wsdl, QName messageName) {
        String targetNamespace = wsdl.getDocumentElement().getAttribute("targetNamespace");
        if (!targetNamespace.equals(messageName.getNamespaceURI())) {
            return null;
        }
        NodeList messages = wsdl.getElementsByTagNameNS(WSDL_NS, "message");
        for (int i = 0; i < messages.getLength(); i++) {
            Element message = (Element) messages.item(i);
            if (messageName.getLocalPart().equals(message.getAttribute("name"))) {
                return message;
            }
        }
        return null;
    }

    private List<QName> partElementQNames(Element message) {
        List<QName> result = new ArrayList<>();
        for (Element part : directChildren(message, WSDL_NS, "part")) {
            String elementAttribute = part.getAttribute("element");
            assertThat(elementAttribute).as("element attribute of message part").isNotBlank();
            result.add(resolveQName(part, elementAttribute));
        }
        return result;
    }

    private List<Element> directChildren(Element parent, String namespace, String localName) {
        List<Element> result = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element
                    && namespace.equals(element.getNamespaceURI())
                    && localName.equals(element.getLocalName())) {
                result.add(element);
            }
        }
        return result;
    }

    private QName resolveQName(Element context, String rawQName) {
        assertThat(rawQName).as("QName attribute value on %s", context.getLocalName()).isNotBlank();

        int separator = rawQName.indexOf(':');
        String prefix = separator >= 0 ? rawQName.substring(0, separator) : null;
        String localName = separator >= 0 ? rawQName.substring(separator + 1) : rawQName;
        String namespace = prefix == null
                ? context.lookupNamespaceURI(null)
                : context.lookupNamespaceURI(prefix);

        assertThat(namespace)
                .as("namespace URI of QName '%s' in scope at %s", rawQName, context.getLocalName())
                .isNotNull();
        return new QName(namespace, localName);
    }
}
