package io.github.mcchaos.distributedcalculator.backend.ws;

/**
 * Protocol-level error before the message is accepted; mapped to a generic
 * SOAP fault without internals.
 */
class ProtocolException extends RuntimeException {

    ProtocolException(String message) {
        super(message);
    }
}
