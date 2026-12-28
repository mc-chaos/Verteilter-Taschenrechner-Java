package io.github.mcchaos.distributedcalculator.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlValue;

/**
 * SOAP header element carrying the correlation ID of a calculation.
 */
@XmlRootElement(name = "correlationId", namespace = CalculationContract.NAMESPACE)
@XmlAccessorType(XmlAccessType.FIELD)
public class CorrelationHeader {

    @XmlValue
    private String value;

    public CorrelationHeader() {
    }

    public CorrelationHeader(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
