package io.github.mcchaos.distributedcalculator.frontend.validation;

/**
 * Input validation error with a generic code and a generic message.
 */
public class InvalidRequestException extends RuntimeException {

    private final String code;

    public InvalidRequestException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
