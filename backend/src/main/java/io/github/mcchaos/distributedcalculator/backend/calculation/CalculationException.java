package io.github.mcchaos.distributedcalculator.backend.calculation;

/**
 * A business error that must be answered through the JMS reply channel,
 * never as a SOAP fault.
 */
public class CalculationException extends RuntimeException {

    private final String code;

    public CalculationException(String code) {
        super(code);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
