package io.github.mcchaos.distributedcalculator.frontend.support;

import java.net.InetAddress;
import java.net.URI;

public final class TestHttp {

    private TestHttp() {
    }

    public static String loopbackHostLiteral() {
        String host = InetAddress.getLoopbackAddress().getHostAddress();
        return host.contains(":") ? "[" + host + "]" : host;
    }

    public static URI uri(int port, String path) {
        return URI.create("http://" + loopbackHostLiteral() + ":" + port + path);
    }

    public static String jsonBody(String a, String b, String operator) {
        return "{\"a\":\"" + a + "\",\"b\":\"" + b + "\",\"operator\":\"" + operator + "\"}";
    }
}
