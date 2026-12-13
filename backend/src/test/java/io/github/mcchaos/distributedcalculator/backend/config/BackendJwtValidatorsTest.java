package io.github.mcchaos.distributedcalculator.backend.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class BackendJwtValidatorsTest {

    private static final String ISSUER = "https://localhost:8443/auth/v1/";
    private static final OAuth2TokenValidator<Jwt> VALIDATOR =
            BackendJwtValidators.withIssuer(ISSUER);

    @Test
    void acceptsAValidBackendAccessToken() {
        assertThat(VALIDATOR.validate(token("valid", builder -> {
        })).hasErrors()).isFalse();
    }

    @Test
    void rejectsATokenWithoutTheBackendAudience() {
        // BE-AUD-NEG: the unexchanged user token carries only frontend.
        OAuth2TokenValidatorResult result = VALIDATOR.validate(token("wrong-audience",
                builder -> builder.audience(List.of("frontend"))));
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsAnIdTokenUsedAsBearer() {
        OAuth2TokenValidatorResult result = VALIDATOR.validate(token("id-token",
                builder -> builder.header("typ", "JWT")));
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsATokenWithoutSubject() {
        OAuth2TokenValidatorResult result = VALIDATOR.validate(token("no-sub",
                builder -> builder.claims(claims -> claims.remove("sub"))));
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsAnExpiredToken() {
        Instant now = Instant.now();
        OAuth2TokenValidatorResult result = VALIDATOR.validate(token("expired",
                builder -> builder.issuedAt(now.minusSeconds(400)).expiresAt(now.minusSeconds(60))));
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    void rejectsATokenFromAnotherIssuer() {
        OAuth2TokenValidatorResult result = VALIDATOR.validate(token("wrong-issuer",
                builder -> builder.issuer("https://elsewhere.example/auth/v1/")));
        assertThat(result.hasErrors()).isTrue();
    }

    private static Jwt token(String name, java.util.function.Consumer<Jwt.Builder> customizer) {
        Instant now = Instant.now();
        Jwt.Builder builder = Jwt.withTokenValue(name)
                .header("alg", "RS256")
                .header("typ", "at+jwt")
                .issuer(ISSUER)
                .subject("user-1")
                .audience(List.of("backend"))
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300));
        customizer.accept(builder);
        return builder.build();
    }
}
