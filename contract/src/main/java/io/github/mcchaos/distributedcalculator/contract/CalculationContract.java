package io.github.mcchaos.distributedcalculator.contract;

/**
 * Names and namespace of the calculator contract.
 *
 * <p>The calculation is asynchronous. The frontend sends a one-way SOAP
 * request with {@code a}, {@code b} and {@code operator}; the correlation ID
 * travels in the SOAP header. The SOAP call has no response element: the
 * backend publishes the result (or a generic error code) to the JMS reply
 * queue, where the frontend consumes it by correlation ID.</p>
 */
public final class CalculationContract {

    /** XML namespace shared by request and response elements. */
    public static final String NAMESPACE = "urn:mcchaos:calculator";

    /** SOAP operation name of the one-way calculation request. */
    public static final String CALCULATE = "calculate";

    /** Root element of the calculation request. */
    public static final String REQUEST_ELEMENT = "calculationRequest";

    /** Root element of the calculation reply message. */
    public static final String RESPONSE_ELEMENT = "calculationResponse";

    /** SOAP header element carrying the correlation ID. */
    public static final String CORRELATION_ID_ELEMENT = "correlationId";

    /** JMS reply queue on which the result is delivered. */
    public static final String REPLY_QUEUE = "calculator.results";

    private CalculationContract() {
    }
}
