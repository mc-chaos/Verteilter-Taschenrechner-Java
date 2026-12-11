package io.github.mcchaos.distributedcalculator.contract;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 * Calculation result shared between frontend and backend.
 *
 * <p>Delivered over the JMS reply queue, not as a SOAP response.</p>
 *
 * @param result    computed result as a decimal string, or {@code null} on error
 * @param errorCode generic error code, or {@code null} on success
 */
@XmlRootElement(name = CalculationContract.RESPONSE_ELEMENT, namespace = CalculationContract.NAMESPACE)
@XmlAccessorType(XmlAccessType.FIELD)
public record CalculationResponse(String result, String errorCode) {
}
