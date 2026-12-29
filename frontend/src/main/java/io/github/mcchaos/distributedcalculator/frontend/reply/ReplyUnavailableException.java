package io.github.mcchaos.distributedcalculator.frontend.reply;

/**
 * Raised when the reply consumer cannot be armed before the SOAP send.
 */
public class ReplyUnavailableException extends RuntimeException {

    public ReplyUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
