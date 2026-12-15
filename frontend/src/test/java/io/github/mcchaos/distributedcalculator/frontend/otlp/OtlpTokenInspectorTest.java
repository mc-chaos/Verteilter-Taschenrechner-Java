package io.github.mcchaos.distributedcalculator.frontend.otlp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class OtlpTokenInspectorTest {

    private static final Instant NOW = Instant.parse("2026-12-14T08:00:00Z");

    static String jwt(String audienceJson, long issuedAt, long expiresAt) {
        String payload = "{\"aud\":" + audienceJson
                + ",\"iat\":" + issuedAt + ",\"exp\":" + expiresAt + "}";
        return "header."
                + Base64.getUrlEncoder().withoutPadding()
                        .encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + ".signature";
    }

    @Test
    void readsASingleAudienceList() {
        OtlpTokenInspector.Claims claims = OtlpTokenInspector.inspect(
                jwt("[\"otlp-collector\"]", NOW.getEpochSecond(), NOW.plusSeconds(300).getEpochSecond()));

        assertThat(claims.hasOnlyAudience("otlp-collector")).isTrue();
        assertThat(claims.lifetimeSeconds()).isEqualTo(300);
    }

    @Test
    void readsATextualAudience() {
        OtlpTokenInspector.Claims claims = OtlpTokenInspector.inspect(
                jwt("\"otlp-collector\"", NOW.getEpochSecond(), NOW.plusSeconds(300).getEpochSecond()));

        assertThat(claims.audience()).containsExactly("otlp-collector");
    }

    @Test
    void detectsAnAdditionalAudience() {
        OtlpTokenInspector.Claims claims = OtlpTokenInspector.inspect(
                jwt("[\"frontend\",\"otlp-collector\"]",
                        NOW.getEpochSecond(), NOW.plusSeconds(300).getEpochSecond()));

        assertThat(claims.hasOnlyAudience("otlp-collector")).isFalse();
    }

    @Test
    void rejectsATokenWithoutExpiry() {
        String payload = "{\"aud\":[\"otlp-collector\"],\"iat\":1}";
        String token = "header."
                + Base64.getUrlEncoder().withoutPadding()
                        .encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + ".signature";

        assertThatThrownBy(() -> OtlpTokenInspector.inspect(token))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAMalformedToken() {
        assertThatThrownBy(() -> OtlpTokenInspector.inspect("not-a-jwt"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
