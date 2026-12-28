package io.github.mcchaos.distributedcalculator.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 * One-way SOAP request carrying the operands and the operator.
 */
@XmlRootElement(name = "calculationRequest", namespace = CalculationContract.NAMESPACE)
@XmlAccessorType(XmlAccessType.FIELD)
public class CalculationRequest {

    private static final String NAMESPACE = CalculationContract.NAMESPACE;

    @XmlElement(namespace = NAMESPACE, required = true)
    private String a;

    @XmlElement(namespace = NAMESPACE, required = true)
    private String b;

    @XmlElement(namespace = NAMESPACE, required = true)
    private String operator;

    public CalculationRequest() {
    }

    public CalculationRequest(String a, String b, String operator) {
        this.a = a;
        this.b = b;
        this.operator = operator;
    }

    public String getA() {
        return a;
    }

    public void setA(String a) {
        this.a = a;
    }

    public String getB() {
        return b;
    }

    public void setB(String b) {
        this.b = b;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }
}
