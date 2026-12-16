package io.github.mcchaos.distributedcalculator.backend.ws;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/**
 * Rejects a SOAP request without a usable correlation header.
 *
 * <p>The correlation ID keys the asynchronous reply, so a request without it
 * can never be answered. The annotated fault makes the endpoint answer with a
 * defined client fault instead of an unhandled exception; the message names
 * the missing header and carries no internal detail.</p>
 */
@SoapFault(faultCode = FaultCode.CLIENT,
        faultStringOrReason = "The correlation header is missing or empty")
public class MissingCorrelationIdException extends RuntimeException {

    public MissingCorrelationIdException() {
        super("The correlation header is missing or empty");
    }
}
