package io.github.mcchaos.distributedcalculator.operator;

/** A business error answered as a generic code, never as a stack trace. */
public class OperatorException extends RuntimeException {

    private final String code;

    public OperatorException(String code) {
        super(code);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
