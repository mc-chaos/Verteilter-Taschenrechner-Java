package io.github.mcchaos.distributedcalculator.operator.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

@SpringBootTest(properties = {
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/",
        "calculator.allowed-azp=backend"
})
class OperatorSecurityTest {

    private static final String ISSUER = "https://localhost:8443/auth/v1/";
    private static final String ALLOWED_AZP = "backend";
    private static final OAuth2TokenValidator<Jwt> VALIDATOR =
            OperatorJwtValidators.withIssuer(ISSUER, ALLOWED_AZP);
    private static final String CALCULATION = "{\"a\":\"2\",\"b\":\"3\",\"operator\":\"add\"}";

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context))
                .build();
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> decode(invocation.getArgument(0)));
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(post("/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validOperatorTokenReachesTheCalculator() throws Exception {
        mockMvc.perform(post("/calculate")
                        .header("Authorization", "Bearer valid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("5"));
    }

    @Test
    void tokenWithoutOperatorAudienceIsRejected() throws Exception {
        // OP-AUD-NEG
        mockMvc.perform(post("/calculate")
                        .header("Authorization", "Bearer wrong-audience")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWithoutInvokeScopeIsRejected() throws Exception {
        mockMvc.perform(post("/calculate")
                        .header("Authorization", "Bearer missing-scope")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenOfAnotherAuthorizedPartyIsRejected() throws Exception {
        mockMvc.perform(post("/calculate")
                        .header("Authorization", "Bearer wrong-azp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void malformedBearerTokenIsRejected() throws Exception {
        // A broken JWT (invalid signature / undecodable token) never reaches the calculator.
        when(jwtDecoder.decode("malformed")).thenThrow(new BadJwtException("Malformed JWT"));
        mockMvc.perform(post("/calculate")
                        .header("Authorization", "Bearer malformed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void idTokenIsRejectedAsBearer() throws Exception {
        // VC-13: an id_token (typ JWT) is not an access token.
        mockMvc.perform(post("/calculate")
                        .header("Authorization", "Bearer id-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    private static Jwt decode(String token) {
        Jwt jwt = token(token);
        OAuth2TokenValidatorResult result = VALIDATOR.validate(jwt);
        if (result.hasErrors()) {
            throw new JwtValidationException("Invalid bearer token", result.getErrors());
        }
        return jwt;
    }

    private static Jwt token(String name) {
        Instant now = Instant.now();
        Jwt.Builder builder = Jwt.withTokenValue(name)
                .header("alg", "RS256")
                .header("typ", "at+jwt")
                .issuer(ISSUER)
                .subject("service-backend")
                .audience(List.of("operator-service"))
                .claim("scope", "operator:invoke")
                .claim("azp", ALLOWED_AZP)
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300));
        switch (name) {
            case "wrong-audience" -> builder.audience(List.of("backend"));
            case "missing-scope" -> builder.claim("scope", "openid profile");
            case "wrong-azp" -> builder.claim("azp", "frontend");
            case "id-token" -> builder.header("typ", "JWT");
            default -> {
                // valid token
            }
        }
        return builder.build();
    }
}
