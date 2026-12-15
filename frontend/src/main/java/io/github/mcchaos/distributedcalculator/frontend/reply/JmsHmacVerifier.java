package io.github.mcchaos.distributedcalculator.frontend.reply;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Verifies the HMAC-SHA256 of a JMS reply before it is delivered
 * (design section 6.4, decision H4; task TASK-34.7.5.4).
 *
 * <p>The canonical encoding is the wire contract fixed by the backend signer
 * (TASK-34.7.5.3):</p>
 * <pre>
 * field  := uint32_be(len(value)) || value          // value as UTF-8, len in bytes
 * input  := field(correlationId) || field(errorFlag) || field(payload)
 * errorFlag := "true" | "false"                      // Boolean.toString
 * mac    := Base64(HMAC-SHA256(key, input))           // standard alphabet, padded
 * </pre>
 *
 * <h2>Key slots and rotation</h2>
 * The bootstrap volume holds {@code jms.hmac.current} and {@code jms.hmac.next}.
 * During a rotation both slots are provisioned, so a reply signed before the
 * shift stays verifiable while the backend already signs with the new key
 * (VC-15 verifier side). The file is re-read on every verification so a
 * rotation needs no restart. Any read or decode problem fails closed: the
 * reply is not delivered.
 */
@Component
public class JmsHmacVerifier {

    /** JMS string property carrying the Base64 MAC. */
    public static final String MAC_PROPERTY = "mac";

    static final String CURRENT_SLOT = "jms.hmac.current";
    static final String NEXT_SLOT = "jms.hmac.next";

    private static final String ALGORITHM = "HmacSHA256";

    /** Design: a key of at least 256 bit. */
    private static final int MIN_KEY_BYTES = 32;

    private static final Logger LOG = LoggerFactory.getLogger(JmsHmacVerifier.class);

    private final Path slotsFile;

    public JmsHmacVerifier(
            @Value("${calculator.reply.hmac.slots-file:/run/bootstrap/jms-hmac-slots.properties}")
            String slotsFile) {
        this.slotsFile = Path.of(slotsFile);
    }

    /**
     * Verifies one reply against every provisioned key slot.
     *
     * @return {@code true} only when the decoded MAC matches under at least
     *         one slot; a missing, malformed or unknown MAC never matches
     */
    public boolean verify(String mac, String correlationId, boolean error, String payload) {
        if (mac == null || mac.isBlank() || correlationId == null || payload == null) {
            return false;
        }
        byte[] actual;
        try {
            actual = Base64.getDecoder().decode(mac.trim());
        } catch (IllegalArgumentException invalid) {
            return false;
        }
        byte[] input = canonical(correlationId, error, payload);
        boolean matches = false;
        for (byte[] key : keys()) {
            // No short circuit: every configured slot is compared so a match
            // under one slot does not reveal itself through timing.
            matches |= constantTimeEquals(hmac(key, input), actual);
        }
        return matches;
    }

    /** Canonical MAC input; mirrors the backend signer's wire contract. */
    public static byte[] canonical(String correlationId, boolean error, String payload) {
        byte[] correlation = field(correlationId);
        byte[] errorFlag = field(Boolean.toString(error));
        byte[] body = field(payload);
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

    private static byte[] field(String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(Integer.BYTES + bytes.length)
                .putInt(bytes.length)
                .put(bytes)
                .array();
    }

    /** All usable key slots; an unreadable or empty file yields none. */
    private List<byte[]> keys() {
        Properties slots = new Properties();
        try (InputStream input = Files.newInputStream(slotsFile)) {
            slots.load(input);
        } catch (IOException error) {
            LOG.warn("JMS HMAC slots file is not readable, reply rejected: {}", slotsFile);
            return List.of();
        }
        List<byte[]> keys = new ArrayList<>(2);
        addKey(keys, slots.getProperty(CURRENT_SLOT));
        addKey(keys, slots.getProperty(NEXT_SLOT));
        if (keys.isEmpty()) {
            LOG.warn("JMS HMAC slots file carries no usable key, reply rejected: {}", slotsFile);
        }
        return keys;
    }

    private static void addKey(List<byte[]> keys, String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return;
        }
        try {
            byte[] key = Base64.getDecoder().decode(encoded.trim());
            if (key.length < MIN_KEY_BYTES) {
                LOG.warn("JMS HMAC key is shorter than 256 bit, slot ignored");
                return;
            }
            keys.add(key);
        } catch (IllegalArgumentException invalid) {
            LOG.warn("JMS HMAC key is not valid Base64, slot ignored");
        }
    }
}
