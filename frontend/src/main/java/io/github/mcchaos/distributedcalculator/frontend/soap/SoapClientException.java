package io.github.mcchaos.distributedcalculator.frontend.soap;

/**
 * Generic SOAP send failure; never exposes transport or fault internals.
 */
public class SoapClientException extends RuntimeException {

    public SoapClientException(String message, Throwable cause) {
        super(message, cause);
    }

    public SoapClientException(String message) {
        super(message);
    }
}
