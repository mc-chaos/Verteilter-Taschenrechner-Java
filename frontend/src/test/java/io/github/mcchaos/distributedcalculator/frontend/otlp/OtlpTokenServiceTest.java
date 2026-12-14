package io.github.mcchaos.distributedcalculator.frontend.otlp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.frontend.soap.TokenExchangeClient;
import io.github.mcchaos.distributedcalculator.frontend.soap.TokenExchangeException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OtlpTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T08:00:00Z");
    private static final String USER_TOKEN =
            OtlpTokenInspectorTest.jwt("[\"frontend\"]", NOW.getEpochSecond(), NOW.plusSeconds(3600).getEpochSecond());

    private final TokenExchangeClient exchangeClient = mock(TokenExchangeClient.class);
    private OtlpTokenService service;

    @BeforeEach
    void setUp() {
        service = new OtlpTokenService(
                exchangeClient,
                new OtlpMintRateLimiter(Clock.fixed(NOW, ZoneOffset.UTC)),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private String otlpToken(String audienceJson, long lifetimeSeconds) {
        return OtlpTokenInspectorTest.jwt(
                audienceJson, NOW.getEpochSecond(), NOW.plusSeconds(lifetimeSeconds).getEpochSecond());
    }

    @Test
    void mintsAShortLivedCollectorToken() {
        String minted = otlpToken("[\"otlp-collector\"]", 300);
        when(exchangeClient.exchange(USER_TOKEN, "otlp-collector")).thenReturn(minted);

        OtlpTokenService.MintResult result = service.mint("session-1", USER_TOKEN);

        assertThat(result.outcome()).isEqualTo(OtlpTokenService.Outcome.MINTED);
        assertThat(result.token()).isEqualTo(minted);
        assertThat(result.expiresInSeconds()).isEqualTo(300);
    }

    @Test
    void acceptsTheClientIdInAdditionToTheCollectorAudience() {
        String minted = otlpToken("[\"frontend\",\"otlp-collector\"]", 300);
        when(exchangeClient.exchange(USER_TOKEN, "otlp-collector")).thenReturn(minted);

        OtlpTokenService.MintResult result = service.mint("session-1", USER_TOKEN);

        assertThat(result.outcome()).isEqualTo(OtlpTokenService.Outcome.MINTED);
        assertThat(result.token()).isEqualTo(minted);
        assertThat(result.expiresInSeconds()).isEqualTo(300);
    }

    @Test
    void rejectsATokenWithoutTheCollectorAudience() {
        when(exchangeClient.exchange(anyString(), anyString()))
                .thenReturn(otlpToken("[\"frontend\"]", 300));

        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.UNAVAILABLE);
    }

    @Test
    void rejectsATokenWithTheBackendAudience() {
        when(exchangeClient.exchange(anyString(), anyString()))
                .thenReturn(otlpToken("[\"backend\",\"otlp-collector\"]", 300));

        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.UNAVAILABLE);
    }

    @Test
    void rejectsATokenLongerThanTheDesignLifetime() {
        when(exchangeClient.exchange(anyString(), anyString()))
                .thenReturn(otlpToken("[\"otlp-collector\"]", 301));

        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.UNAVAILABLE);
    }

    @Test
    void rejectsAnExpiredToken() {
        String expired = OtlpTokenInspectorTest.jwt(
                "[\"otlp-collector\"]", NOW.minusSeconds(300).getEpochSecond(), NOW.getEpochSecond());
        when(exchangeClient.exchange(anyString(), anyString())).thenReturn(expired);

        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.UNAVAILABLE);
    }

    @Test
    void neverReturnsTheApiAccessToken() {
        String sameAsUser = OtlpTokenInspectorTest.jwt(
                "[\"otlp-collector\"]", NOW.getEpochSecond(), NOW.plusSeconds(300).getEpochSecond());
        when(exchangeClient.exchange(anyString(), anyString())).thenReturn(sameAsUser);

        assertThat(service.mint("session-1", sameAsUser).outcome())
                .isEqualTo(OtlpTokenService.Outcome.UNAVAILABLE);
    }

    @Test
    void reportsAFailedExchangeAsUnavailable() {
        when(exchangeClient.exchange(anyString(), anyString()))
                .thenThrow(new TokenExchangeException("exchange failed"));

        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.UNAVAILABLE);
    }

    @Test
    void rateLimitsTheSecondMintWithinThirtySeconds() {
        when(exchangeClient.exchange(anyString(), anyString()))
                .thenReturn(otlpToken("[\"otlp-collector\"]", 300));

        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.MINTED);
        assertThat(service.mint("session-1", USER_TOKEN).outcome())
                .isEqualTo(OtlpTokenService.Outcome.RATE_LIMITED);
    }
}
