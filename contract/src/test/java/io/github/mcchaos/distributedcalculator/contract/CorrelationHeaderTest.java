package io.github.mcchaos.distributedcalculator.contract;

import java.lang.reflect.Field;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlValue;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationHeaderTest {

    private static final String NAMESPACE = "urn:mcchaos:calculator";
    private static final String CORRELATION_ID = "123e4567-e89b-12d3-a456-426614174000";

    @Test
    void noArgConstructorAndSetterRoundTripValue() {
        CorrelationHeader header = new CorrelationHeader();

        header.setValue(CORRELATION_ID);

        assertThat(header.getValue()).isEqualTo(CORRELATION_ID);
    }

    @Test
    void valueConstructorPopulatesValue() {
        CorrelationHeader header = new CorrelationHeader(CORRELATION_ID);

        assertThat(header.getValue()).isEqualTo(CORRELATION_ID);
    }

    @Test
    void rootElementIsCorrelationIdInCalculatorNamespace() {
        XmlRootElement root = CorrelationHeader.class.getAnnotation(XmlRootElement.class);

        assertThat(root).as("@XmlRootElement on CorrelationHeader").isNotNull();
        assertThat(root.name()).isEqualTo("correlationId");
        assertThat(root.namespace()).isEqualTo(NAMESPACE);
    }

    @Test
    void valueFieldIsMappedByFieldAccessAsXmlValue() throws Exception {
        XmlAccessorType accessorType = CorrelationHeader.class.getAnnotation(XmlAccessorType.class);

        assertThat(accessorType).as("@XmlAccessorType on CorrelationHeader").isNotNull();
        assertThat(accessorType.value()).isEqualTo(XmlAccessType.FIELD);

        Field value = CorrelationHeader.class.getDeclaredField("value");

        assertThat(value.getType()).as("type of field value").isEqualTo(String.class);
        assertThat(value.getAnnotation(XmlValue.class)).as("@XmlValue on field value").isNotNull();
    }
}
