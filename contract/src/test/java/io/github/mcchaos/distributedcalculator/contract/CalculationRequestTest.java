package io.github.mcchaos.distributedcalculator.contract;

import java.lang.reflect.Field;
import java.util.List;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CalculationRequestTest {

    private static final String NAMESPACE = "urn:mcchaos:calculator";

    @Test
    void noArgConstructorAndSettersRoundTripFields() {
        CalculationRequest request = new CalculationRequest();

        request.setA("12");
        request.setB("-4");
        request.setOperator("add");

        assertThat(request.getA()).isEqualTo("12");
        assertThat(request.getB()).isEqualTo("-4");
        assertThat(request.getOperator()).isEqualTo("add");
    }

    @Test
    void allArgsConstructorPopulatesFields() {
        CalculationRequest request = new CalculationRequest("12", "-4", "add");

        assertThat(request.getA()).isEqualTo("12");
        assertThat(request.getB()).isEqualTo("-4");
        assertThat(request.getOperator()).isEqualTo("add");
    }

    @Test
    void rootElementIsCalculationRequestInCalculatorNamespace() {
        XmlRootElement root = CalculationRequest.class.getAnnotation(XmlRootElement.class);

        assertThat(root).as("@XmlRootElement on CalculationRequest").isNotNull();
        assertThat(root.name()).isEqualTo("calculationRequest");
        assertThat(root.namespace()).isEqualTo(NAMESPACE);
    }

    @Test
    void fieldsAreMappedByFieldAccess() {
        XmlAccessorType accessorType = CalculationRequest.class.getAnnotation(XmlAccessorType.class);

        assertThat(accessorType).as("@XmlAccessorType on CalculationRequest").isNotNull();
        assertThat(accessorType.value()).isEqualTo(XmlAccessType.FIELD);
    }

    @Test
    void operandsAndOperatorAreRequiredXmlElementsInCalculatorNamespace() throws Exception {
        for (String name : List.of("a", "b", "operator")) {
            Field field = CalculationRequest.class.getDeclaredField(name);

            assertThat(field.getType()).as("type of field %s", name).isEqualTo(String.class);

            XmlElement element = field.getAnnotation(XmlElement.class);
            assertThat(element).as("@XmlElement on field %s", name).isNotNull();
            assertThat(element.namespace()).as("namespace of field %s", name).isEqualTo(NAMESPACE);
            assertThat(element.required()).as("required of field %s", name).isTrue();
        }
    }
}
