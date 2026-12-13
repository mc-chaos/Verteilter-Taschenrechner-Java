package io.github.mcchaos.distributedcalculator.backend.config;

import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

/**
 * Validators for bearer tokens presented at the SOAP endpoint.
 *
 * <p>The backend requires its own audience {@code backend} (the exchanged
 * token), the JOSE header type {@code at+jwt} and a present non-empty
 * {@code sub}. An {@code id_token} (header type {@code JWT}) and a token
 * without the backend audience are rejected before the endpoint is
 * dispatched (BE-AUD-NEG).</p>
 */
public final class BackendJwtValidators {

    public static final String BACKEND_AUDIENCE = "backend";
    public static final String ACCESS_TOKEN_TYPE = "at+jwt";

    private static final String ERROR_URI = "https://tools.ietf.org/html/rfc6750#section-3.1";

    private BackendJwtValidators() {
    }

    /** Timestamp and issuer checks plus the backend bearer rules. */
    public static OAuth2TokenValidator<Jwt> withIssuer(String issuer) {
        // The default validator list rejects the at+jwt header type, so the
        // list is built explicitly (design section 4, TASK-34.4.6).
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtIssuerValidator(issuer),
                new BackendAudienceValidator(),
                new AccessTokenTypeValidator(),
                new SubjectValidator());
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", description, ERROR_URI));
    }

    static final class BackendAudienceValidator implements OAuth2TokenValidator<Jwt> {

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            List<String> audience = jwt.getAudience();
            if (audience == null || !audience.contains(BACKEND_AUDIENCE)) {
                return failure("The token does not carry the backend audience");
            }
            return OAuth2TokenValidatorResult.success();
        }
    }

    static final class AccessTokenTypeValidator implements OAuth2TokenValidator<Jwt> {

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            Object type = jwt.getHeaders().get("typ");
            if (!ACCESS_TOKEN_TYPE.equals(type)) {
                return failure("The token is not an access token (typ at+jwt)");
            }
            return OAuth2TokenValidatorResult.success();
        }
    }

    static final class SubjectValidator implements OAuth2TokenValidator<Jwt> {

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            String subject = jwt.getSubject();
            if (subject == null || subject.isBlank()) {
                return failure("The token carries no subject");
            }
            return OAuth2TokenValidatorResult.success();
        }
    }
}
