package io.github.mcchaos.distributedcalculator.contract;

import java.util.Set;

/**
 * Shared constants for the calculation message contract.
 */
public final class CalculationContract {

    public static final String NAMESPACE = "urn:mcchaos:calculator";
    public static final String REQUEST_ELEMENT = "calculationRequest";
    public static final String REPLY_QUEUE = "calculator.results";
    public static final Set<String> OPERATORS = Set.of("add", "sub", "mul", "div");
    public static final String OPERATION = "calculate";
    public static final String CORRELATION_HEADER = "correlationId";

    private CalculationContract() {
    }
}
