package io.github.mcchaos.distributedcalculator.frontend.soap;

import java.io.IOException;
import java.net.HttpURLConnection;
import javax.net.ssl.HttpsURLConnection;
import org.springframework.boot.ssl.SslBundle;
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
 *
 * <p>When an {@link SslBundle} is supplied (the {@code mtls} profile), its
 * socket factory is installed on an {@link HttpsURLConnection} before the
 * connection is opened, so the SOAP call presents the client certificate and
 * trusts only the bundle's CA.</p>
 */
public class BearerTokenMessageSender extends HttpUrlConnectionMessageSender {

    private final BackendTokenInterceptor tokenInterceptor;
    private final SslBundle sslBundle;

    public BearerTokenMessageSender(BackendTokenInterceptor tokenInterceptor) {
        this(tokenInterceptor, null);
    }

    public BearerTokenMessageSender(BackendTokenInterceptor tokenInterceptor, SslBundle sslBundle) {
        this.tokenInterceptor = tokenInterceptor;
        this.sslBundle = sslBundle;
    }

    @Override
    protected void prepareConnection(HttpURLConnection connection) throws IOException {
        if (sslBundle != null) {
            if (!(connection instanceof HttpsURLConnection https)) {
                // A bundle cannot protect a plaintext connection. Failing here
                // is safer than silently sending the request without mTLS.
                throw new IOException(
                        "mTLS is configured but the SOAP target is not HTTPS: "
                                + connection.getURL());
            }
            // Must be set before connect(): the factory is captured when the
            // TLS handshake starts.
            https.setSSLSocketFactory(sslBundle.createSslContext().getSocketFactory());
        }
        super.prepareConnection(connection);
        connection.setRequestProperty(
                BackendTokenInterceptor.AUTHORIZATION, tokenInterceptor.authorizationHeader());
    }
}
