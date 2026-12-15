package io.github.mcchaos.distributedcalculator.operator.config;

import java.util.Collection;
import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

/**
 * Validators for bearer tokens presented at the operator services.
 *
 * <p>The operator services are a machine-to-machine surface. They require
 * audience {@code operator-service}, the JOSE header type {@code at+jwt},
 * scope {@code operator:invoke} and the explicitly assigned authorized party
 * ({@code azp}) of the backend client. {@code sub} is deliberately not
 * evaluated: service identity follows from client, audience and scope, never
 * from a user subject (VC-6). An {@code id_token} (header type {@code JWT})
 * is rejected as a bearer token (VC-13), and a token without the operator
 * audience is rejected (OP-AUD-NEG).</p>
 */
public final class OperatorJwtValidators {

    public static final String OPERATOR_AUDIENCE = "operator-service";
    public static final String REQUIRED_SCOPE = "operator:invoke";
    public static final String ACCESS_TOKEN_TYPE = "at+jwt";

    private static final String ERROR_URI = "https://tools.ietf.org/html/rfc6750#section-3.1";

    private OperatorJwtValidators() {
    }

    /** Timestamp and issuer checks plus the operator bearer rules. */
    public static OAuth2TokenValidator<Jwt> withIssuer(String issuer, String allowedAzp) {
        // The default validator list rejects the at+jwt header type, so the
        // list is built explicitly (design section 4, TASK-34.4.6).
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtIssuerValidator(issuer),
                new OperatorAudienceValidator(),
                new AccessTokenTypeValidator(),
                new ScopeValidator(),
                new AuthorizedPartyValidator(allowedAzp));
    }

    private static OAuth2TokenValidatorResult failure(String description) {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", description, ERROR_URI));
    }

    static final class OperatorAudienceValidator implements OAuth2TokenValidator<Jwt> {

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            List<String> audience = jwt.getAudience();
            if (audience == null || !audience.contains(OPERATOR_AUDIENCE)) {
                return failure("The token does not carry the operator-service audience");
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

    static final class ScopeValidator implements OAuth2TokenValidator<Jwt> {

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            if (!scopes(jwt).contains(REQUIRED_SCOPE)) {
                return failure("The token does not carry the operator:invoke scope");
            }
            return OAuth2TokenValidatorResult.success();
        }

        private static List<String> scopes(Jwt jwt) {
            Object claim = jwt.getClaim("scope");
            if (claim instanceof String value) {
                return List.of(value.trim().split("\\s+"));
            }
            if (claim instanceof Collection<?> values) {
                return values.stream().map(String::valueOf).toList();
            }
            return List.of();
        }
    }

    static final class AuthorizedPartyValidator implements OAuth2TokenValidator<Jwt> {

        private final String allowedAzp;

        AuthorizedPartyValidator(String allowedAzp) {
            this.allowedAzp = allowedAzp;
        }

        @Override
        public OAuth2TokenValidatorResult validate(Jwt jwt) {
            String azp = jwt.getClaimAsString("azp");
            if (allowedAzp == null || allowedAzp.isBlank() || !allowedAzp.equals(azp)) {
                return failure("The token is not issued for the assigned authorized party");
            }
            return OAuth2TokenValidatorResult.success();
        }
    }
}
