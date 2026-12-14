package io.github.mcchaos.distributedcalculator.frontend.soap;

import java.io.IOException;
import java.net.HttpURLConnection;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;

/**
 * SOAP client interceptor that attaches the exchanged backend token to the
 * HTTP {@code Authorization} header of every outgoing calculator call.
 *
 * <p>The exchange happens while the connection is prepared, before any request
 * bytes are written. If it fails, {@link BackendTokenInterceptor} raises
 * {@link TokenExchangeException} and no SOAP request is sent (H4). The header
 * carries only the exchanged backend-audience token, never the user token
 * (FR-50, VC-4).</p>
 */
public class BearerTokenMessageSender extends HttpUrlConnectionMessageSender {

    private final BackendTokenInterceptor tokenInterceptor;

    public BearerTokenMessageSender(BackendTokenInterceptor tokenInterceptor) {
        this.tokenInterceptor = tokenInterceptor;
    }

    @Override
    protected void prepareConnection(HttpURLConnection connection) throws IOException {
        super.prepareConnection(connection);
        connection.setRequestProperty(
                BackendTokenInterceptor.AUTHORIZATION, tokenInterceptor.authorizationHeader());
    }
}
