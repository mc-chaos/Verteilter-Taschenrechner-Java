package io.github.mcchaos.distributedcalculator.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 * Reply DTO delivered through the JMS reply queue.
 */
@XmlRootElement(name = "calculationResponse", namespace = CalculationContract.NAMESPACE)
@XmlAccessorType(XmlAccessType.FIELD)
public class CalculationResponse {

    private static final String NAMESPACE = CalculationContract.NAMESPACE;

    @XmlElement(namespace = NAMESPACE, required = false)
    private String result;

    @XmlElement(namespace = NAMESPACE, required = false)
    private String errorCode;

    public CalculationResponse() {
    }

    public CalculationResponse(String result, String errorCode) {
        this.result = result;
        this.errorCode = errorCode;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }
}
