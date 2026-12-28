package io.github.mcchaos.distributedcalculator.contract;

import java.lang.reflect.Field;
import java.util.List;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CalculationResponseTest {

    private static final String NAMESPACE = "urn:mcchaos:calculator";

    @Test
    void noArgConstructorAndSettersRoundTripFields() {
        CalculationResponse response = new CalculationResponse();

        response.setResult("42");
        response.setErrorCode(null);

        assertThat(response.getResult()).isEqualTo("42");
        assertThat(response.getErrorCode()).isNull();
    }

    @Test
    void doneResultConstructorPopulatesResultAndLeavesErrorCodeNull() {
        CalculationResponse response = new CalculationResponse("42", null);

        assertThat(response.getResult()).isEqualTo("42");
        assertThat(response.getErrorCode()).isNull();
    }

    @Test
    void errorConstructorPopulatesErrorCodeAndLeavesResultNull() {
        CalculationResponse response = new CalculationResponse(null, "INVALID_OPERAND");

        assertThat(response.getResult()).isNull();
        assertThat(response.getErrorCode()).isEqualTo("INVALID_OPERAND");
    }

    @Test
    void rootElementIsCalculationResponseInCalculatorNamespace() {
        XmlRootElement root = CalculationResponse.class.getAnnotation(XmlRootElement.class);

        assertThat(root).as("@XmlRootElement on CalculationResponse").isNotNull();
        assertThat(root.name()).isEqualTo("calculationResponse");
        assertThat(root.namespace()).isEqualTo(NAMESPACE);
    }

    @Test
    void fieldsAreMappedByFieldAccess() {
        XmlAccessorType accessorType = CalculationResponse.class.getAnnotation(XmlAccessorType.class);

        assertThat(accessorType).as("@XmlAccessorType on CalculationResponse").isNotNull();
        assertThat(accessorType.value()).isEqualTo(XmlAccessType.FIELD);
    }

    @Test
    void resultAndErrorCodeAreOptionalXmlElementsInCalculatorNamespace() throws Exception {
        for (String name : List.of("result", "errorCode")) {
            Field field = CalculationResponse.class.getDeclaredField(name);

            assertThat(field.getType()).as("type of field %s", name).isEqualTo(String.class);

            XmlElement element = field.getAnnotation(XmlElement.class);
            assertThat(element).as("@XmlElement on field %s", name).isNotNull();
            assertThat(element.namespace()).as("namespace of field %s", name).isEqualTo(NAMESPACE);
            assertThat(element.required()).as("required of field %s", name).isFalse();
        }
    }
}
