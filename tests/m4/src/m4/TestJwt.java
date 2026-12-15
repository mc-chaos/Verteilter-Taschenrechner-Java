package m4;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.util.Date;
import java.util.List;

/** Test issuer: generates an RSA key pair, serves its JWKS and mints tokens. */
final class TestJwt implements AutoCloseable {

    static final String ISSUER = "https://localhost:8443/auth/v1/";
    private static final String KEY_ID = "m4-test-key";

    private final KeyPair pair;
    private final KeyPair foreignPair;
    private final HttpServer server;

    TestJwt() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        pair = generator.generateKeyPair();
        foreignPair = generator.generateKeyPair();

        RSAKey jwk = new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                .keyID(KEY_ID)
                .build();
        byte[] jwks = new JWKSet(jwk).toString().getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/jwks", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, jwks.length);
            exchange.getResponseBody().write(jwks);
            exchange.close();
        });
        server.start();
    }

    String jwksUri() {
        return "http://localhost:" + server.getAddress().getPort() + "/jwks";
    }

    String valid(String sub, List<String> roles) {
        return token(sub, roles, ISSUER, List.of("frontend"), "at+jwt", false, false);
    }

    String withoutSub() {
        return token(null, List.of("user"), ISSUER, List.of("frontend"), "at+jwt", false, false);
    }

    String idToken() {
        return token("user-1", List.of("user"), ISSUER, List.of("frontend"), "JWT", false, false);
    }

    String wrongIssuer() {
        return token("user-1", List.of("user"), "https://evil.example/auth/v1/",
                List.of("frontend"), "at+jwt", false, false);
    }

    String expired() {
        return token("user-1", List.of("user"), ISSUER, List.of("frontend"), "at+jwt", true, false);
    }

    String foreignSignature() {
        return token("user-1", List.of("user"), ISSUER, List.of("frontend"), "at+jwt", false, true);
    }

    private String token(String sub, List<String> roles, String issuer, List<String> audience,
                         String type, boolean expired, boolean foreignKey) {
        try {
            long now = System.currentTimeMillis();
            JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                    .issuer(issuer)
                    .audience(audience)
                    .issueTime(new Date(now - 10_000))
                    .expirationTime(new Date(expired ? now - 60_000 : now + 300_000))
                    .claim("roles", roles);
            if (sub != null) {
                claims.subject(sub);
            }
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .type(new JOSEObjectType(type))
                    .keyID(KEY_ID)
                    .build(), claims.build());
            if (foreignKey) {
                jwt.sign(new RSASSASigner(foreignPair.getPrivate()));
            } else {
                jwt.sign(new RSASSASigner(pair.getPrivate()));
            }
            return jwt.serialize();
        } catch (Exception error) {
            throw new IllegalStateException(error);
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
