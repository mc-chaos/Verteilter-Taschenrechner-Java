package io.github.mcchaos.distributedcalculator.frontend.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class FakeSoapBackend implements AutoCloseable {

    public record RecordedRequest(String method, String path, Map<String, String> headers, String body) {

        public String header(String name) {
            return headers.get(name.toLowerCase(Locale.ROOT));
        }

        public String contentType() {
            return header("content-type");
        }

        public String soapAction() {
            return header("soapaction");
        }
    }

    public record Response(int status, String body, String contentType) {

        public static Response ok() {
            return new Response(200, "", "text/xml; charset=UTF-8");
        }

        public static Response status(int status, String body) {
            return new Response(status, body, "text/xml; charset=UTF-8");
        }
    }

    @FunctionalInterface
    public interface Responder {
        Response respond(RecordedRequest request) throws Exception;
    }

    private final HttpServer server;
    private final AtomicReference<Responder> responder = new AtomicReference<>(request -> Response.ok());
    private final AtomicInteger requestCount = new AtomicInteger();
    private final AtomicReference<RecordedRequest> lastRequest = new AtomicReference<>();
    private final AtomicReference<Throwable> handlerFailure = new AtomicReference<>();

    public FakeSoapBackend() {
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException ex) {
            throw new IllegalStateException("cannot start fake SOAP backend", ex);
        }
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "fake-soap-backend");
            thread.setDaemon(true);
            return thread;
        }));
        server.start();
    }

    public void reset() {
        responder.set(request -> Response.ok());
        requestCount.set(0);
        lastRequest.set(null);
        handlerFailure.set(null);
    }

    public void setResponder(Responder responder) {
        this.responder.set(responder);
    }

    public int requestCount() {
        return requestCount.get();
    }

    public RecordedRequest lastRequest() {
        return lastRequest.get();
    }

    public Throwable handlerFailure() {
        return handlerFailure.get();
    }

    public RecordedRequest awaitRequest(Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (requestCount.get() > 0) {
                return lastRequest.get();
            }
            Thread.sleep(10);
        }
        return lastRequest.get();
    }

    public String baseUri() {
        return "http://" + hostLiteral() + ":" + server.getAddress().getPort();
    }

    public String uri(String path) {
        return baseUri() + path;
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            byte[] rawBody = exchange.getRequestBody().readAllBytes();
            Map<String, String> headers = new LinkedHashMap<>();
            exchange.getRequestHeaders().forEach((name, values) ->
                    headers.put(name.toLowerCase(Locale.ROOT),
                            values.isEmpty() ? "" : values.get(0)));
            RecordedRequest request = new RecordedRequest(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    headers,
                    new String(rawBody, StandardCharsets.UTF_8));
            lastRequest.set(request);
            requestCount.incrementAndGet();

            Response response;
            try {
                response = responder.get().respond(request);
            } catch (Throwable failure) {
                handlerFailure.set(failure);
                response = Response.status(500, "");
            }

            byte[] responseBody = response.body() == null
                    ? new byte[0]
                    : response.body().getBytes(StandardCharsets.UTF_8);
            if (response.contentType() != null) {
                exchange.getResponseHeaders().set("Content-Type", response.contentType());
            }
            exchange.sendResponseHeaders(response.status(), responseBody.length == 0 ? -1 : responseBody.length);
            if (responseBody.length > 0) {
                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(responseBody);
                }
            }
            exchange.close();
        } catch (Throwable failure) {
            handlerFailure.set(failure);
            exchange.close();
        }
    }

    private static String hostLiteral() {
        String host = InetAddress.getLoopbackAddress().getHostAddress();
        return host.contains(":") ? "[" + host + "]" : host;
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
