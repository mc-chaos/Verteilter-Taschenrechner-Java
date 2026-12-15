package io.github.mcchaos.distributedcalculator.frontend.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class FrontendJwtValidatorsTest {

    private static final String ISSUER = "https://localhost:8443/auth/v1/";

    private final OAuth2TokenValidator<Jwt> validator =
            FrontendJwtValidators.withIssuer(ISSUER);

    @Test
    void acceptsValidAccessToken() {
        OAuth2TokenValidatorResult result = validator.validate(validToken().build());

        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    void rejectsTokenWithoutFrontendAudience() {
        // FE-AUD-NEG
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().audience(List.of("backend")).build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsOtlpCollectorAudienceEvenWithFrontend() {
        // FE-OTLP-NEG
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().audience(List.of("frontend", "otlp-collector")).build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsAdditionalAudienceBecauseExactlyFrontendIsRequired() {
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().audience(List.of("frontend", "backend")).build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsIdTokenPresentedAsBearer() {
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().header("typ", "JWT").build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsMissingSubject() {
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().claims(claims -> claims.remove("sub")).build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsBlankSubject() {
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().subject("   ").build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsExpiredToken() {
        Instant now = Instant.now();
        OAuth2TokenValidatorResult result = validator.validate(validToken()
                .issuedAt(now.minusSeconds(400))
                .expiresAt(now.minusSeconds(60))
                .build());

        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsForeignIssuer() {
        OAuth2TokenValidatorResult result = validator
                .validate(validToken().issuer("https://other.example/auth/v1/").build());

        assertThat(result.hasErrors()).isTrue();
    }

    private static Jwt.Builder validToken() {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .header("typ", "at+jwt")
                .issuer(ISSUER)
                .subject("user-1")
                .audience(List.of("frontend"))
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300));
    }
}
