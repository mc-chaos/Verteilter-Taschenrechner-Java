package io.github.mcchaos.distributedcalculator.backend.reply;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Objects;
import java.util.Properties;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Signs JMS replies with HMAC-SHA256 (design section 6.4, decision H4).
 *
 * <p>No bearer token travels the reply hop. The MAC binds exactly the fields
 * the frontend evaluates, in this fixed order: correlation ID, error flag,
 * XML payload.</p>
 *
 * <h2>Canonical encoding contract (fixed for TASK-34.7.5.4)</h2>
 * <pre>
 * field  := uint32_be(len(value)) || value          // value as UTF-8, len in bytes
 * input  := field(correlationId) || field(errorFlag) || field(payload)
 * errorFlag := "true" | "false"                      // Boolean.toString
 * mac    := Base64(HMAC-SHA256(key, input))           // standard alphabet, padded
 * </pre>
 * The JMS string property carrying the MAC is {@value #MAC_PROPERTY}. The
 * verifier must decode the Base64 value and compare the raw bytes in
 * constant time with {@link MessageDigest#isEqual(byte[], byte[])} (see
 * {@link #constantTimeEquals(byte[], byte[])}); there is no partial
 * acceptance.
 *
 * <h2>Key slots and rotation</h2>
 * The slots file provisioned by TASK-34.7.3.2 holds {@code jms.hmac.current}
 * and {@code jms.hmac.next}. Rotation shifts {@code next} to {@code current}
 * and generates a fresh {@code next}. The backend signs with {@code next}
 * whenever it is present: the freshly generated key is the new one, and the
 * key used before the shift stays the {@code current} slot afterwards, so an
 * in-flight reply remains verifiable across the rotation (VC-15). The file is
 * re-read on every signature so a rotation needs no restart.
 */
@Component
public class JmsHmacSigner {

    /** JMS string property carrying the Base64 MAC. */
    public static final String MAC_PROPERTY = "mac";

    static final String CURRENT_SLOT = "jms.hmac.current";
    static final String NEXT_SLOT = "jms.hmac.next";

    private static final String ALGORITHM = "HmacSHA256";

    /** Design: a key of at least 256 bit. */
    private static final int MIN_KEY_BYTES = 32;

    private final Path slotsFile;

    public JmsHmacSigner(
            @Value("${calculator.reply.hmac.slots-file:/run/bootstrap/jms-hmac-slots.properties}")
            String slotsFile) {
        this.slotsFile = Path.of(slotsFile);
    }

    /**
     * Signs one reply over its correlation ID, error flag and payload.
     *
     * @return the Base64 MAC for the {@value #MAC_PROPERTY} property
     */
    public String sign(String correlationId, boolean error, String payload) {
        byte[] mac = hmac(signingKey(), canonical(correlationId, error, payload));
        return Base64.getEncoder().encodeToString(mac);
    }

    /** Canonical MAC input; the wire contract for the frontend verifier. */
    public static byte[] canonical(String correlationId, boolean error, String payload) {
        byte[] correlation = field(correlationId, "correlationId");
        byte[] errorFlag = field(Boolean.toString(error), "errorFlag");
        byte[] body = field(payload, "payload");
        ByteBuffer input = ByteBuffer.allocate(correlation.length + errorFlag.length + body.length);
        return input.put(correlation).put(errorFlag).put(body).array();
    }

    /** HMAC-SHA256 of {@code input} under {@code key}. */
    public static byte[] hmac(byte[] key, byte[] input) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(key, ALGORITHM));
            return mac.doFinal(input);
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("HMAC-SHA256 is not available", error);
        }
    }

    /**
     * Constant-time comparison of a decoded MAC with the expected value.
     *
     * <p>{@link MessageDigest#isEqual(byte[], byte[])} does not short-circuit
     * on the first differing byte. A missing value never matches.</p>
     */
    public static boolean constantTimeEquals(byte[] expected, byte[] actual) {
        return expected != null && actual != null && MessageDigest.isEqual(expected, actual);
    }

    private static byte[] field(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(Integer.BYTES + bytes.length)
                .putInt(bytes.length)
                .put(bytes)
                .array();
    }

    private byte[] signingKey() {
        Properties slots = new Properties();
        try (InputStream input = Files.newInputStream(slotsFile)) {
            slots.load(input);
        } catch (IOException error) {
            throw new IllegalStateException(
                    "JMS HMAC slots file is not readable: " + slotsFile, error);
        }
        String encoded = slots.getProperty(NEXT_SLOT);
        if (encoded == null || encoded.isBlank()) {
            encoded = slots.getProperty(CURRENT_SLOT);
        }
        if (encoded == null || encoded.isBlank()) {
            throw new IllegalStateException(
                    "JMS HMAC slots file carries no key: " + slotsFile);
        }
        byte[] key;
        try {
            key = Base64.getDecoder().decode(encoded.trim());
        } catch (IllegalArgumentException error) {
            throw new IllegalStateException("JMS HMAC key is not valid Base64", error);
        }
        if (key.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JMS HMAC key is shorter than 256 bit");
        }
        return key;
    }
}
