package io.github.mcchaos.distributedcalculator.frontend.session;

/** The IdP refused the refresh grant; the session must end. */
public class RefreshFailedException extends RuntimeException {

    public RefreshFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
