package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ssl.SslBundle;

class BearerTokenMessageSenderTest {

    private static final URI ENDPOINT = URI.create("http://localhost:1/ws");

    private final UserTokenProvider userTokenProvider = mock(UserTokenProvider.class);
    private final TokenExchangeClient tokenExchangeClient = mock(TokenExchangeClient.class);
    private final BackendTokenInterceptor interceptor =
            new BackendTokenInterceptor(userTokenProvider, tokenExchangeClient);

    @Test
    void setsTheExchangedBackendTokenAsBearerHeader() throws IOException {
        when(userTokenProvider.currentUserToken()).thenReturn("user-token");
        when(tokenExchangeClient.exchangeForBackend("user-token")).thenReturn("backend-token");
        HttpURLConnection connection = connection();

        new TestableSender(interceptor).prepare(connection);

        assertThat(connection.getRequestProperty("Authorization"))
                .isEqualTo("Bearer backend-token")
                .doesNotContain("user-token");
    }

    @Test
    void bundleWithPlainHttpTargetFailsInsteadOfSendingPlaintext() throws IOException {
        HttpURLConnection connection = connection();

        assertThatThrownBy(() -> new TestableSender(interceptor, mock(SslBundle.class))
                .prepare(connection))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("not HTTPS");
        assertThat(connection.getRequestProperty("Authorization")).isNull();
    }

    @Test
    void setsNoHeaderWhenTheExchangeFails() throws IOException {
        when(userTokenProvider.currentUserToken()).thenReturn("user-token");
        when(tokenExchangeClient.exchangeForBackend("user-token"))
                .thenThrow(new TokenExchangeException("exchange failed"));
        HttpURLConnection connection = connection();

        assertThatThrownBy(() -> new TestableSender(interceptor).prepare(connection))
                .isInstanceOf(TokenExchangeException.class);
        assertThat(connection.getRequestProperty("Authorization")).isNull();
    }

    private static HttpURLConnection connection() throws IOException {
        return new RecordingConnection();
    }

    /** Captures request headers without opening a socket. */
    private static final class RecordingConnection extends HttpURLConnection {

        private final Map<String, String> headers = new HashMap<>();

        private RecordingConnection() throws IOException {
            super(ENDPOINT.toURL());
        }

        @Override
        public void setRequestProperty(String key, String value) {
            headers.put(key, value);
        }

        @Override
        public String getRequestProperty(String key) {
            return headers.get(key);
        }

        @Override
        public void connect() {
            // no network in the unit test
        }

        @Override
        public void disconnect() {
            // no network in the unit test
        }

        @Override
        public boolean usingProxy() {
            return false;
        }
    }

    /** Exposes the protected transport hook without opening a connection. */
    private static final class TestableSender extends BearerTokenMessageSender {

        private TestableSender(BackendTokenInterceptor tokenInterceptor) {
            super(tokenInterceptor);
        }

        private TestableSender(BackendTokenInterceptor tokenInterceptor, SslBundle sslBundle) {
            super(tokenInterceptor, sslBundle);
        }

        private void prepare(HttpURLConnection connection) throws IOException {
            prepareConnection(connection);
        }
    }
}
