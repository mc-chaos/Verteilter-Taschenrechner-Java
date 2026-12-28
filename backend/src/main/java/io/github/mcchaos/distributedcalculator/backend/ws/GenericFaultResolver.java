package io.github.mcchaos.distributedcalculator.backend.ws;

import java.util.Locale;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.context.MessageContext;
import org.springframework.ws.server.EndpointExceptionResolver;
import org.springframework.ws.soap.SoapMessage;

/**
 * Turns every endpoint exception into a generic SOAP fault without internals.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GenericFaultResolver implements EndpointExceptionResolver {

    static final String GENERIC_REASON = "Invalid request";
    static final String GENERIC_SERVER_REASON = "Internal error";

    @Override
    public boolean resolveException(MessageContext messageContext, Object endpoint,
            Exception ex) {
        WebServiceMessage response = messageContext.getResponse();
        if (response instanceof SoapMessage soapMessage) {
            if (ex instanceof ProtocolException) {
                soapMessage.getSoapBody().addClientOrSenderFault(GENERIC_REASON, Locale.ENGLISH);
            } else {
                soapMessage.getSoapBody().addServerOrReceiverFault(GENERIC_SERVER_REASON, Locale.ENGLISH);
            }
            return true;
        }
        return false;
    }
}
