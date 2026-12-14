package io.github.mcchaos.distributedcalculator.frontend.otlp;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Reads the claims of a minted OTLP token without verifying its signature.
 *
 * <p>The token comes straight from the IdP over the server-side TLS
 * connection; the collector is the component that verifies signature, issuer,
 * audience and expiry against the JWKS. The endpoint only inspects the claims
 * so it never hands a wrong-audience or long-lived token to the browser
 * (VC-16 endpoint half, VC-2 lifetime half).</p>
 */
public final class OtlpTokenInspector {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private OtlpTokenInspector() {
    }

    /** Claims the endpoint cares about. */
    public record Claims(List<String> audience, Instant issuedAt, Instant expiresAt) {

        /** True when the audience list carries exactly {@code expected}. */
        public boolean hasOnlyAudience(String expected) {
            return audience.equals(List.of(expected));
        }

        /** True when the audience list carries {@code expected} among others. */
        public boolean hasAudience(String expected) {
            return audience.contains(expected);
        }

        public long lifetimeSeconds() {
            return Duration.between(issuedAt, expiresAt).toSeconds();
        }
    }

    /**
     * Parses the payload of a JWT.
     *
     * @throws IllegalArgumentException if the token is malformed or lacks
     *         {@code aud}, {@code iat} or {@code exp}
     */
    public static Claims inspect(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("No token to inspect");
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Token is not a JWT");
        }
        JsonNode payload;
        try {
            payload = MAPPER.readTree(Base64.getUrlDecoder().decode(parts[1]));
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("Token payload is not readable", error);
        }

        List<String> audience = new ArrayList<>();
        JsonNode aud = payload.path("aud");
        if (aud.isTextual()) {
            audience.add(aud.asText());
        } else if (aud.isArray()) {
            aud.forEach(entry -> audience.add(entry.asText()));
        } else {
            throw new IllegalArgumentException("Token carries no audience");
        }
        return new Claims(
                List.copyOf(audience),
                Instant.ofEpochSecond(requiredLong(payload, "iat")),
                Instant.ofEpochSecond(requiredLong(payload, "exp")));
    }

    private static long requiredLong(JsonNode payload, String field) {
        JsonNode value = payload.path(field);
        if (!value.canConvertToLong()) {
            throw new IllegalArgumentException("Token carries no " + field);
        }
        return value.asLong();
    }
}
