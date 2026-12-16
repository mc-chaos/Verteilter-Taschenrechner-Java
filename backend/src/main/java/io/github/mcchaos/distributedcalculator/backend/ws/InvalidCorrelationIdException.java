package io.github.mcchaos.distributedcalculator.backend.ws;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

/**
 * Rejects a SOAP request whose correlation header is no usable UUID.
 *
 * <p>The correlation ID is a UUID (FR-32) and keys the asynchronous reply as
 * well as the {@code correlation_id VARCHAR(255)} column. A malformed value
 * would otherwise fail deep in the persistence layer as an unhandled server
 * fault. The annotated fault turns it into a defined client fault with a
 * message that carries no internal detail.</p>
 */
@SoapFault(faultCode = FaultCode.CLIENT,
        faultStringOrReason = "The correlation header is not a valid UUID")
public class InvalidCorrelationIdException extends RuntimeException {

    public InvalidCorrelationIdException() {
        super("The correlation header is not a valid UUID");
    }
}
