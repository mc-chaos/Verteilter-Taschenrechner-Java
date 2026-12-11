package io.github.mcchaos.distributedcalculator.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 * Calculation input shared between frontend and backend.
 *
 * <p>Sent as the one-way SOAP request. The correlation ID is carried in the
 * SOAP header, not in this payload.</p>
 *
 * @param a        first operand, as a decimal string
 * @param b        second operand, as a decimal string
 * @param operator one of {@code add}, {@code sub}, {@code mul}, {@code div}
 */
@XmlRootElement(name = CalculationContract.REQUEST_ELEMENT, namespace = CalculationContract.NAMESPACE)
@XmlAccessorType(XmlAccessType.FIELD)
public record CalculationRequest(String a, String b, String operator) {

    /** XML namespace shared by request and response elements. */
    public static final String NAMESPACE = CalculationContract.NAMESPACE;
}
