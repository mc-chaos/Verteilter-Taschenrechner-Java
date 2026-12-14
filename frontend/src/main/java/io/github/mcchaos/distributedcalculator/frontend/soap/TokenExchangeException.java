package io.github.mcchaos.distributedcalculator.frontend.soap;

/**
 * Signals that no backend-audience token could be obtained for a SOAP call.
 *
 * <p>The caller must reject the call: there is deliberately no fallback to the
 * original user token or to an unauthenticated request (FR-50, H4).</p>
 */
public class TokenExchangeException extends RuntimeException {

    public TokenExchangeException(String message) {
        super(message);
    }

    public TokenExchangeException(String message, Throwable cause) {
        super(message, cause);
    }
}
