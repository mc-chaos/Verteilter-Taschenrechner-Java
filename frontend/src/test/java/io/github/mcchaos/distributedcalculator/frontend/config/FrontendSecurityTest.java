package io.github.mcchaos.distributedcalculator.frontend.config;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-security;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/"
})
class FrontendSecurityTest {

    private static final String ISSUER = "https://localhost:8443/auth/v1/";
    private static final OAuth2TokenValidator<Jwt> VALIDATOR =
            FrontendJwtValidators.withIssuer(ISSUER);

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
        mockMvc.perform(get("/api/results/unknown"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenReachesTheApi() throws Exception {
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer valid"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminTokenReachesTheApi() throws Exception {
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer admin"))
                .andExpect(status().isNotFound());
    }

    @Test
    void tokenWithoutFrontendAudienceIsRejected() throws Exception {
        // FE-AUD-NEG
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer wrong-audience"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void otlpCollectorTokenIsRejectedEvenWithFrontendAudience() throws Exception {
        // FE-OTLP-NEG
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer otlp"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void idTokenIsRejectedAsBearer() throws Exception {
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer id-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingSubjectIsRejected() throws Exception {
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer no-sub"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/results/unknown").header("Authorization", "Bearer expired"))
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
                .subject("user-1")
                .audience(List.of("frontend"))
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300));
        switch (name) {
            case "admin" -> builder.claim("roles", List.of("admin"));
            case "wrong-audience" -> builder.audience(List.of("backend"));
            case "otlp" -> builder.audience(List.of("frontend", "otlp-collector"));
            case "id-token" -> builder.header("typ", "JWT");
            case "no-sub" -> builder.claims(claims -> claims.remove("sub"));
            case "expired" -> builder
                    .issuedAt(now.minusSeconds(400))
                    .expiresAt(now.minusSeconds(60));
            default -> {
                // valid token
            }
        }
        return builder.build();
    }
}
