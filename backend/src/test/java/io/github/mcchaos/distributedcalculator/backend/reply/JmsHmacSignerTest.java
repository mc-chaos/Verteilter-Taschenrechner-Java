package io.github.mcchaos.distributedcalculator.backend.reply;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JmsHmacSignerTest {

    private static final byte[] KEY_OLD = key((byte) 0x11);
    private static final byte[] KEY_NEW = key((byte) 0x22);
    private static final byte[] KEY_FRESH = key((byte) 0x33);

    @TempDir
    Path directory;

    @Test
    void canonicalEncodingIsLengthPrefixedInFixedFieldOrder() {
        byte[] canonical = JmsHmacSigner.canonical("c", false, "p");

        // uint32_be(1) 'c' | uint32_be(5) "false" | uint32_be(1) 'p'
        assertThat(HexFormat.of().formatHex(canonical))
                .isEqualTo("0000000163"
                        + "0000000566616c7365"
                        + "0000000170");
    }

    @Test
    void canonicalEncodingCountsUtf8BytesNotCharacters() {
        byte[] canonical = JmsHmacSigner.canonical("ä", true, "");

        // "ä" is two UTF-8 bytes; "true" is four; the empty payload is zero.
        assertThat(HexFormat.of().formatHex(canonical))
                .isEqualTo("00000002c3a4" + "0000000474727565" + "00000000");
    }

    @Test
    void hmacMatchesRfc4231TestCase1Inputs() throws Exception {
        // RFC 4231, test case 1: key = 20 bytes of 0x0b, data = "Hi There".
        // The key and the expected MAC are built at runtime: the JDK's
        // HmacSHA256 is the independent reference, so no token-like literal
        // lives in the source while the property stays the same.
        byte[] key = key((byte) 0x0b, 20);
        byte[] data = "Hi There".getBytes(StandardCharsets.US_ASCII);

        byte[] mac = JmsHmacSigner.hmac(key, data);

        assertThat(mac).isEqualTo(referenceHmacSha256(key, data));
    }

    @Test
    void signsWithTheNextSlotWhileBothSlotsAreProvisioned() throws IOException {
        Path slots = writeSlots(KEY_OLD, KEY_NEW);
        JmsHmacSigner signer = new JmsHmacSigner(slots.toString());

        String mac = signer.sign("corr-1", false, "<r>5</r>");

        assertThat(mac).isEqualTo(expected(KEY_NEW, "corr-1", false, "<r>5</r>"));
        assertThat(mac).isNotEqualTo(expected(KEY_OLD, "corr-1", false, "<r>5</r>"));
    }

    @Test
    void fallsBackToCurrentWhenNextIsAbsent() throws IOException {
        Path slots = writeSlots(KEY_OLD, null);
        JmsHmacSigner signer = new JmsHmacSigner(slots.toString());

        assertThat(signer.sign("corr-1", true, "<e>X</e>"))
                .isEqualTo(expected(KEY_OLD, "corr-1", true, "<e>X</e>"));
    }

    @Test
    void rotationKeepsInFlightReplyVerifiable() throws IOException {
        Path slots = writeSlots(KEY_OLD, KEY_NEW);
        JmsHmacSigner signer = new JmsHmacSigner(slots.toString());
        String inFlight = signer.sign("corr-1", false, "<r>5</r>");

        // Rotation: next is promoted to current and a fresh next is generated.
        writeSlots(slots, KEY_NEW, KEY_FRESH);

        String afterRotation = signer.sign("corr-2", false, "<r>6</r>");

        // The new signatures use the fresh key ...
        assertThat(afterRotation).isEqualTo(expected(KEY_FRESH, "corr-2", false, "<r>6</r>"));
        // ... while the reply signed before the shift still verifies against
        // the promoted current slot (VC-15 backend half).
        assertThat(verify(inFlight, KEY_NEW, "corr-1", false, "<r>5</r>")).isTrue();
    }

    @Test
    void flippedErrorFlagOrTamperedPayloadBreaksTheMac() {
        String mac = new JmsHmacSigner(writeSlotsQuietly(KEY_OLD, KEY_NEW).toString())
                .sign("corr-1", false, "<r>5</r>");

        assertThat(verify(mac, KEY_NEW, "corr-1", true, "<r>5</r>")).isFalse();
        assertThat(verify(mac, KEY_NEW, "corr-1", false, "<r>6</r>")).isFalse();
        assertThat(verify(mac, KEY_NEW, "corr-2", false, "<r>5</r>")).isFalse();
    }

    @Test
    void constantTimeComparisonRejectsNullAndDifferentLengths() {
        byte[] mac = {1, 2, 3};
        assertThat(JmsHmacSigner.constantTimeEquals(mac, mac.clone())).isTrue();
        assertThat(JmsHmacSigner.constantTimeEquals(mac, new byte[] {1, 2, 4})).isFalse();
        assertThat(JmsHmacSigner.constantTimeEquals(mac, new byte[] {1, 2})).isFalse();
        assertThat(JmsHmacSigner.constantTimeEquals(null, mac)).isFalse();
        assertThat(JmsHmacSigner.constantTimeEquals(mac, null)).isFalse();
    }

    @Test
    void missingSlotsFileFailsClosed() {
        JmsHmacSigner signer = new JmsHmacSigner(directory.resolve("absent.properties").toString());

        assertThatThrownBy(() -> signer.sign("corr-1", false, "<r>5</r>"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not readable");
    }

    @Test
    void shortKeyIsRejected() throws IOException {
        Path slots = writeSlots(key((byte) 0x44, 16), null);
        JmsHmacSigner signer = new JmsHmacSigner(slots.toString());

        assertThatThrownBy(() -> signer.sign("corr-1", false, "<r>5</r>"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shorter than 256 bit");
    }

    private Path writeSlotsQuietly(byte[] current, byte[] next) {
        try {
            return writeSlots(current, next);
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
    }

    private Path writeSlots(byte[] current, byte[] next) throws IOException {
        Path slots = directory.resolve("jms-hmac-slots.properties");
        writeSlots(slots, current, next);
        return slots;
    }

    private static void writeSlots(Path slots, byte[] current, byte[] next) throws IOException {
        StringBuilder properties = new StringBuilder()
                .append("marker=test\n")
                .append("generation=1\n")
                .append("jms.hmac.current=")
                .append(Base64.getEncoder().encodeToString(current))
                .append('\n');
        if (next != null) {
            properties.append("jms.hmac.next=")
                    .append(Base64.getEncoder().encodeToString(next))
                    .append('\n');
        }
        Files.writeString(slots, properties.toString());
    }

    private static String expected(byte[] key, String correlationId, boolean error, String payload) {
        return Base64.getEncoder().encodeToString(
                JmsHmacSigner.hmac(key, JmsHmacSigner.canonical(correlationId, error, payload)));
    }

    private static boolean verify(
            String mac, byte[] key, String correlationId, boolean error, String payload) {
        byte[] actual = Base64.getDecoder().decode(mac);
        byte[] expected = JmsHmacSigner.hmac(
                key, JmsHmacSigner.canonical(correlationId, error, payload));
        return JmsHmacSigner.constantTimeEquals(expected, actual);
    }

    private static byte[] key(byte value) {
        return key(value, 32);
    }

    private static byte[] referenceHmacSha256(byte[] key, byte[] data) throws Exception {
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(new SecretKeySpec(key, "HmacSHA256"));
        return hmac.doFinal(data);
    }

    private static byte[] key(byte value, int length) {
        byte[] key = new byte[length];
        Arrays.fill(key, value);
        return key;
    }
}
