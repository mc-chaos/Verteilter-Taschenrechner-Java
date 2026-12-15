package io.github.mcchaos.distributedcalculator.frontend.config;

import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

/**
 * Validators for bearer tokens presented at the frontend REST API.
 *
 * <p>The frontend demands exactly audience {@code frontend}: a token that also
 * carries {@code otlp-collector} is rejected even when {@code frontend} is
 * present (FE-OTLP-NEG), so an OTLP token can never double as an API token.
 * The JOSE header type must be {@code at+jwt}, which rejects an {@code id_token}
 * (header type {@code JWT}) as a bearer token, and {@code sub} must be present
 * and non-empty (a service token without {@code sub} is rejected on user paths).
 */
public final class FrontendJwtValidators {

    public static final String FRONTEND_AUDIENCE = "frontend";
    public static final String OTLP_COLLECTOR_AUDIENCE = "otlp-collector";
    public static final String ACCESS_TOKEN_TYPE = "at+jwt";

    private static final String ERROR_URI = "https://tools.ietf.org/html/rfc6750#section-3.1";

    private FrontendJwtValidators() {
    }

    /** Timestamp and issuer checks plus the frontend bearer rules. */
    public static OAuth2TokenValidator<Jwt> withIssuer(String issuer) {
        // The default validator list rejects the at+jwt header type, so the
        // list is built explicitly (design section 4, TASK-34.4.6).
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtIssuerValidator(issuer),
                new FrontendAudienceValidator(),
                new AccessTokenTypeValidator(),
                new SubjectValidator());
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", description, ERROR_URI));
    }

    static final class FrontendAudienceValidator implements OAuth2TokenValidator<Jwt> {

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            List<String> audience = jwt.getAudience();
            if (audience == null || !audience.contains(FRONTEND_AUDIENCE)) {
                return failure("The token does not carry the frontend audience");
            }
            if (audience.contains(OTLP_COLLECTOR_AUDIENCE)) {
                return failure("The token carries the otlp-collector audience");
            }
            if (audience.size() != 1) {
                return failure("The token must carry exactly the frontend audience");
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
