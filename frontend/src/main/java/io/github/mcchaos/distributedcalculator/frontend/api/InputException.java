package io.github.mcchaos.distributedcalculator.frontend.api;

/** Input error mapped to HTTP 400 with a generic code and message. */
public class InputException extends RuntimeException {

    private final String code;

    public InputException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
