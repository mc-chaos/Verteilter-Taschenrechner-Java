package io.github.mcchaos.distributedcalculator.contract;

import java.util.Set;

/**
 * Shared constants for the calculation message contract.
 */
public final class CalculationContract {

    public static final String NAMESPACE = "urn:mcchaos:calculator";
    public static final String REQUEST_ELEMENT = "calculationRequest";
    public static final String RESPONSE_ELEMENT = "calculationResponse";
    public static final String REPLY_QUEUE = "calculator.results";
    public static final Set<String> OPERATORS = Set.of("add", "sub", "mul", "div");
    public static final String OPERATION = "calculate";
    public static final String CORRELATION_HEADER = "correlationId";
    public static final String TRACEPARENT_HEADER = "traceparent";
    public static final String TRACESTATE_HEADER = "tracestate";
    public static final String ERROR_FLAG_PROPERTY = "error";
    public static final String ERROR_INVALID_OPERAND = "INVALID_OPERAND";
    public static final String ERROR_DIVISION_BY_ZERO = "DIVISION_BY_ZERO";

    private CalculationContract() {
    }
}
