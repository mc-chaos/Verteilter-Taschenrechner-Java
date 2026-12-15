package io.github.mcchaos.distributedcalculator.frontend.otlp;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mcchaos.distributedcalculator.frontend.session.BffSession;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import java.time.Instant;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

/**
 * Endpoint half of VC-16 and S11: the mint endpoint requires the BFF session,
 * is CSRF-protected and maps the mint outcomes to HTTP status codes without a
 * token on the error paths.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-otlp;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/"
})
class OtlpTokenWebTest {

    private static final String CSRF_HEADER = "X-CSRF-TOKEN";
    private static final Pattern CSRF_VALUE = Pattern.compile("\"token\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private OtlpTokenService otlpTokens;

    private MockMvc mockMvc;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context))
                .build();
        Instant now = Instant.now();
        session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("user-1", null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")))));
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                now, now.plusSeconds(3600), "refresh-1", "id-1", now, now));
    }

    @Test
    void requiresTheAuthenticatedBffSession() throws Exception {
        MockHttpSession withoutBff = new MockHttpSession();
        withoutBff.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("user-1", null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")))));

        mockMvc.perform(post("/api/otlp-token")
                        .session(withoutBff)
                        .header(CSRF_HEADER, csrfValue(withoutBff)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAPostWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/otlp-token").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void returnsTheMintedToken() throws Exception {
        when(otlpTokens.mint(session.getId(), "access-1"))
                .thenReturn(new OtlpTokenService.MintResult(
                        OtlpTokenService.Outcome.MINTED, "otlp-token", 300));

        mockMvc.perform(post("/api/otlp-token")
                        .session(session)
                        .header(CSRF_HEADER, csrfValue(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("otlp-token"))
                .andExpect(jsonPath("$.expires_in").value(300));
    }

    @Test
    void answersExcessMintsWith429AndNoToken() throws Exception {
        when(otlpTokens.mint(session.getId(), "access-1"))
                .thenReturn(new OtlpTokenService.MintResult(
                        OtlpTokenService.Outcome.RATE_LIMITED, null, 0));

        mockMvc.perform(post("/api/otlp-token")
                        .session(session)
                        .header(CSRF_HEADER, csrfValue(session)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void answersAnUnusableExchangeWithoutAToken() throws Exception {
        when(otlpTokens.mint(session.getId(), "access-1"))
                .thenReturn(new OtlpTokenService.MintResult(
                        OtlpTokenService.Outcome.UNAVAILABLE, null, 0));

        mockMvc.perform(post("/api/otlp-token")
                        .session(session)
                        .header(CSRF_HEADER, csrfValue(session)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    private String csrfValue(MockHttpSession target) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/csrf").session(target))
                .andExpect(status().isOk())
                .andReturn();
        Matcher matcher = CSRF_VALUE.matcher(result.getResponse().getContentAsString());
        if (!matcher.find()) {
            throw new AssertionError("No CSRF token in response");
        }
        return matcher.group(1);
    }
}
