package io.github.mcchaos.distributedcalculator.backend.calculation;

/**
 * Signals that no service token is available for the operator-service call.
 *
 * <p>The message is generic and carries no credential value. Callers must map
 * this to a failed operator call; they must not continue without a token.</p>
 */
public class ServiceTokenException extends RuntimeException {

    public ServiceTokenException(String message) {
        super(message);
    }

    public ServiceTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
