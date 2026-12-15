package m4;

import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import io.github.mcchaos.distributedcalculator.frontend.reply.JmsHmacVerifier;
import io.github.mcchaos.distributedcalculator.frontend.reply.ReplyConsumer;
import io.github.mcchaos.distributedcalculator.frontend.soap.BackendTokenInterceptor;
import io.github.mcchaos.distributedcalculator.frontend.soap.BearerTokenMessageSender;
import io.github.mcchaos.distributedcalculator.frontend.soap.SoapCalculationClient;
import io.github.mcchaos.distributedcalculator.frontend.soap.TokenExchangeClient;
import io.github.mcchaos.distributedcalculator.frontend.soap.TokenExchangeException;
import io.github.mcchaos.distributedcalculator.frontend.soap.UserTokenProvider;
import io.github.mcchaos.distributedcalculator.frontend.validation.CalculationInputValidator.ValidatedInput;
import com.sun.net.httpserver.HttpServer;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.Message;
import jakarta.jms.MessageConsumer;
import jakarta.jms.MessageListener;
import jakarta.jms.Queue;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.client.RestClient;
import org.springframework.ws.WebServiceMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessage;
import org.springframework.ws.soap.saaj.SaajSoapMessageFactory;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.WebServiceConnection;
import org.springframework.ws.transport.WebServiceMessageSender;

/**
 * SOAP-CARRIER-CC, JMS-MAC-CC and the SOAP-hop token exchange (VC-4).
 *
 * <p>SOAP-CARRIER-CC: the exchanged backend token travels only in the HTTP
 * {@code Authorization} header, never in the SOAP envelope. JMS-MAC-CC: a
 * valid MAC is accepted; a tampered payload, a missing signature and a wrong
 * correlation ID are discarded and leave the waiting request in the timeout
 * path. The exchange hop runs against a local token endpoint double, so the
 * backend-audience token is proven at the interface without the compose
 * stack.</p>
 */
final class CarrierMacChecks {

    // Generated at runtime instead of a hard-coded literal: the checks only
    // need one consistent 256-bit key per run, not a fixed value.
    private static final byte[] HMAC_KEY = randomKey();

    private CarrierMacChecks() {
    }

    static void run(Checks c) throws Exception {
        soapCarrier(c);
        jmsMac(c);
        exchangeHop(c);
    }

    // --- SOAP-CARRIER-CC ---------------------------------------------------

    private static void soapCarrier(Checks c) throws Exception {
        AtomicReference<String> exchanged = new AtomicReference<>("backend-token");
        BackendTokenInterceptor interceptor = new BackendTokenInterceptor(
                () -> "user-token",
                new TokenExchangeClient(RestClient.builder(), "http://localhost:1/token", "id", "s") {
                    @Override
                    public String exchangeForBackend(String userToken) {
                        return exchanged.get();
                    }
                });

        RecordingConnection connection = new RecordingConnection();
        new TestableSender(interceptor).prepare(connection);
        String authorization = connection.properties.get("Authorization");
        c.equal("SOAP-CARRIER-CC-1", "the Authorization header carries the exchanged token",
                "Bearer backend-token", authorization);
        c.check("SOAP-CARRIER-CC-2", "no header carries the user token",
                connection.properties.values().stream().noneMatch(value -> value.contains("user-token")),
                connection.properties.toString());
        c.check("SOAP-CARRIER-CC-3", "the exchanged token is only in Authorization",
                connection.properties.entrySet().stream()
                        .filter(entry -> entry.getValue().contains("backend-token"))
                        .map(Map.Entry::getKey).toList().equals(List.of("Authorization")),
                connection.properties.toString());

        // The SOAP envelope itself never carries a token.
        SaajSoapMessageFactory factory = new SaajSoapMessageFactory();
        factory.afterPropertiesSet();
        CapturingSender sender = new CapturingSender();
        WebServiceTemplate template = new WebServiceTemplate(factory);
        template.setMessageSender(sender);
        SoapCalculationClient client = new SoapCalculationClient(template,
                new ObjectProvider<>() {
                    @Override
                    public io.micrometer.tracing.Tracer getObject() {
                        throw new UnsupportedOperationException();
                    }

                    @Override
                    public io.micrometer.tracing.Tracer getIfAvailable() {
                        return null;
                    }
                }, "http://localhost:1/ws");
        client.send("carrier-corr", new ValidatedInput("6", "7", "*"));
        ByteArrayOutputStream envelope = new ByteArrayOutputStream();
        ((SaajSoapMessage) sender.sent).getSaajMessage().writeTo(envelope);
        String xml = envelope.toString(StandardCharsets.UTF_8);
        c.check("SOAP-CARRIER-CC-4", "the envelope carries the correlation ID and operands",
                xml.contains("carrier-corr") && xml.contains(">6<") && xml.contains(">7<"), xml);
        c.check("SOAP-CARRIER-CC-5", "the envelope carries no user or backend token",
                !xml.contains("user-token") && !xml.contains("backend-token"), xml);
        c.check("SOAP-CARRIER-CC-6", "the message is a SOAP envelope, not a token container",
                xml.contains("Envelope") && xml.contains("Body"), xml);
    }

    // --- JMS-MAC-CC --------------------------------------------------------

    private static void jmsMac(Checks c) throws Exception {
        Path slots = Files.createTempFile("m4-hmac", ".properties");
        Files.writeString(slots, "jms.hmac.current="
                + Base64.getEncoder().encodeToString(HMAC_KEY) + "\n");
        try {
            JmsHmacVerifier verifier = new JmsHmacVerifier(slots.toString());
            String correlation = "mac-corr";
            String payload = "<reply><result>42</result></reply>";
            String valid = mac(correlation, false, payload);

            c.check("JMS-MAC-CC-1", "a valid MAC is accepted",
                    verifier.verify(valid, correlation, false, payload), valid);
            c.check("JMS-MAC-CC-2", "a tampered payload is rejected",
                    !verifier.verify(valid, correlation, false,
                            "<reply><result>43</result></reply>"), "tampered");
            c.check("JMS-MAC-CC-3", "a missing signature is rejected",
                    !verifier.verify(null, correlation, false, payload)
                            && !verifier.verify("  ", correlation, false, payload), "null/blank");
            c.check("JMS-MAC-CC-4", "a wrong correlation ID is rejected",
                    !verifier.verify(valid, "other-corr", false, payload), "other-corr");
            c.check("JMS-MAC-CC-5", "a MAC under a foreign key is rejected",
                    !verifier.verify(mac(correlation, false, payload, foreignKey()),
                            correlation, false, payload), "foreign key");
        } finally {
            Files.deleteIfExists(slots);
        }

        // The consumer discards a bad reply and leaves the request in the
        // timeout path; only a verified reply resolves it.
        deliver(c, "JMS-MAC-CC-6", true, "<reply><result>42</result></reply>", null, false);
        deliver(c, "JMS-MAC-CC-7", false, "<reply><result>43</result></reply>",
                "<reply><result>42</result></reply>", false);
        deliver(c, "JMS-MAC-CC-8", false, "<reply><result>42</result></reply>", "missing", false);
        deliver(c, "JMS-MAC-CC-9", false, "<reply><result>42</result></reply>", null, true);
    }

    private static void deliver(Checks c, String id, boolean expectDelivered, String payload,
                                String macPayload, boolean wrongCorrelation) throws Exception {
        Path slots = Files.createTempFile("m4-hmac", ".properties");
        Files.writeString(slots, "jms.hmac.current="
                + Base64.getEncoder().encodeToString(HMAC_KEY) + "\n");
        PendingResults pending = new PendingResults(Duration.ofMillis(150), Duration.ofSeconds(60));
        try {
            JmsHmacVerifier verifier = new JmsHmacVerifier(slots.toString());
            FakeJms jms = new FakeJms();
            ReplyConsumer consumer = new ReplyConsumer(jms.factory, pending, verifier);
            String correlation = "deliver-" + id;
            consumer.arm(correlation, "user1-sub");
            String messageCorrelation = wrongCorrelation ? "other-id" : correlation;
            String mac = macPayload == null
                    ? mac(messageCorrelation, false, payload) : macPayload;
            jms.listener.onMessage(jms.textMessage(messageCorrelation, mac, payload, false));

            PendingResults.Snapshot immediate = pending.get(correlation, "user1-sub");
            if (expectDelivered) {
                c.check(id, "a valid reply resolves the waiting request",
                        immediate != null && PendingResults.DONE.equals(immediate.status())
                                && "42".equals(immediate.result()),
                        String.valueOf(immediate));
            } else {
                boolean stillWaiting = immediate != null
                        && PendingResults.PENDING.equals(immediate.status());
                Thread.sleep(350);
                PendingResults.Snapshot later = pending.get(correlation, "user1-sub");
                c.check(id, "a rejected reply is discarded and the request times out",
                        stillWaiting && later != null
                                && PendingResults.TIMEOUT.equals(later.status()),
                        "immediate=" + immediate + " later=" + later);
            }
        } finally {
            Files.deleteIfExists(slots);
        }
    }

    // --- SOAP-hop exchange (VC-4) -----------------------------------------

    private static void exchangeHop(Checks c) throws Exception {
        AtomicReference<String> form = new AtomicReference<>("");
        AtomicReference<String> authorization = new AtomicReference<>("");
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<String> mode = new AtomicReference<>("ok");
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/token", exchange -> {
            calls.incrementAndGet();
            form.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authorization.set(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            String json;
            int status;
            switch (mode.get()) {
                case "fail" -> {
                    status = 400;
                    json = "{\"error\":\"invalid_request\"}";
                }
                case "bad-type" -> {
                    status = 200;
                    json = "{\"access_token\":\"backend-token\",\"token_type\":\"N_A\"}";
                }
                default -> {
                    status = 200;
                    json = "{\"access_token\":\"backend-token\",\"token_type\":\"Bearer\"}";
                }
            }
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            String tokenUri = "http://localhost:" + server.getAddress().getPort() + "/token";
            TokenExchangeClient client =
                    new TokenExchangeClient(RestClient.builder(), tokenUri, "frontend", "secret");

            String exchangedBackend = client.exchangeForBackend("user-token");
            c.equal("SOAP-HOP-1", "the exchange returns the backend token", "backend-token", exchangedBackend);
            c.check("SOAP-HOP-2", "the exchange sends the user token as subject",
                    form.get().contains("subject_token" + "=user-token"), form.get());
            c.check("SOAP-HOP-3", "the exchange requests the backend audience",
                    form.get().contains("audience=backend"), form.get());
            c.check("SOAP-HOP-4", "the exchange authenticates the frontend client",
                    authorization.get().startsWith("Basic "), authorization.get());

            int before = calls.get();
            client.exchangeForBackend("user-token");
            c.equal("SOAP-HOP-5", "the exchange is not cached", before + 1, calls.get());

            mode.set("fail");
            boolean failed = false;
            try {
                client.exchangeForBackend("user-token");
            } catch (TokenExchangeException expected) {
                failed = true;
            }
            c.check("SOAP-HOP-6", "a failed exchange is rejected with no fallback", failed, "failed=" + failed);

            mode.set("bad-type");
            boolean badType = false;
            try {
                client.exchangeForBackend("user-token");
            } catch (TokenExchangeException expected) {
                badType = true;
            }
            c.check("SOAP-HOP-7", "an unusable exchange response is rejected", badType,
                    "badType=" + badType);

            mode.set("ok");
            int beforeBlank = calls.get();
            boolean blankRejected = false;
            try {
                client.exchangeForBackend(" ");
            } catch (TokenExchangeException expected) {
                blankRejected = true;
            }
            c.equal("SOAP-HOP-8", "a blank user token is rejected without a request",
                    beforeBlank, calls.get());
            c.check("SOAP-HOP-8-CC", "the blank token is rejected, not exchanged",
                    blankRejected, "rejected=" + blankRejected);
        } finally {
            server.stop(0);
        }
    }

    // --- helpers -----------------------------------------------------------

    private static byte[] randomKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return key;
    }

    /** A key that is guaranteed to differ from {@link #HMAC_KEY}. */
    private static byte[] foreignKey() {
        byte[] key = HMAC_KEY.clone();
        for (int index = 0; index < key.length; index++) {
            key[index] ^= (byte) 0xff;
        }
        return key;
    }

    private static String mac(String correlation, boolean error, String payload) {
        return mac(correlation, error, payload, HMAC_KEY);
    }

    private static String mac(String correlation, boolean error, String payload, byte[] key) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(key, "HmacSHA256"));
            return Base64.getEncoder()
                    .encodeToString(hmac.doFinal(JmsHmacVerifier.canonical(correlation, error, payload)));
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static final class TestableSender extends BearerTokenMessageSender {
        TestableSender(BackendTokenInterceptor interceptor) {
            super(interceptor);
        }

        void prepare(HttpURLConnection connection) throws java.io.IOException {
            prepareConnection(connection);
        }
    }

    private static final class RecordingConnection extends HttpURLConnection {
        private final Map<String, String> properties = new LinkedHashMap<>();

        RecordingConnection() {
            super(toUrl());
        }

        private static java.net.URL toUrl() {
            try {
                return URI.create("http://localhost/ws").toURL();
            } catch (java.net.MalformedURLException impossible) {
                throw new IllegalStateException(impossible);
            }
        }

        @Override
        public void setRequestProperty(String key, String value) {
            properties.put(key, value);
        }

        @Override
        public void connect() {
        }

        @Override
        public void disconnect() {
        }

        @Override
        public boolean usingProxy() {
            return false;
        }
    }

    /** Captures the SOAP message the client would send. */
    private static final class CapturingSender implements WebServiceMessageSender {
        private WebServiceMessage sent;

        @Override
        public WebServiceConnection createConnection(URI uri) {
            return new WebServiceConnection() {
                @Override
                public URI getUri() {
                    return uri;
                }

                @Override
                public void send(WebServiceMessage message) {
                    sent = message;
                }

                @Override
                public WebServiceMessage receive(
                        org.springframework.ws.WebServiceMessageFactory factory) {
                    return null;
                }

                @Override
                public boolean hasError() {
                    return false;
                }

                @Override
                public String getErrorMessage() {
                    return null;
                }

                @Override
                public void close() {
                }
            };
        }

        @Override
        public boolean supports(URI uri, WebServiceMessageSender.UriSource uriSource) {
            return true;
        }
    }

    /** Minimal JMS doubles for the reply consumer; no broker involved. */
    private static final class FakeJms {
        private MessageListener listener;
        private final ConnectionFactory factory;

        FakeJms() {
            Queue queue = proxy(Queue.class, (object, method, args) -> null);
            MessageConsumer consumer = proxy(MessageConsumer.class, (object, method, args) -> {
                if ("setMessageListener".equals(method.getName())) {
                    listener = (MessageListener) args[0];
                }
                return null;
            });
            Session session = proxy(Session.class, (object, method, args) -> switch (method.getName()) {
                case "createQueue" -> queue;
                case "createConsumer" -> consumer;
                default -> null;
            });
            Connection connection = proxy(Connection.class, (object, method, args) ->
                    "createSession".equals(method.getName()) ? session : null);
            factory = proxy(ConnectionFactory.class, (object, method, args) ->
                    "createConnection".equals(method.getName()) ? connection : null);
        }

        TextMessage textMessage(String correlation, String mac, String payload, boolean error) {
            return proxy(TextMessage.class, (object, method, args) -> switch (method.getName()) {
                case "getText" -> payload;
                case "getJMSCorrelationID" -> correlation;
                case "getStringProperty" -> "mac".equals(args[0]) ? mac : null;
                case "getBooleanProperty" -> "error".equals(args[0]) ? error : false;
                default -> null;
            });
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }
}
