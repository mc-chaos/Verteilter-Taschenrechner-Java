package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mcchaos.distributedcalculator.frontend.reply.ReplyConsumer;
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
import org.springframework.http.MediaType;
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
 * Web path of AC1: an authenticated browser session reaches the SOAP token
 * exchange with the BFF session token; a request without a session is rejected
 * with 401 before any exchange.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-soap-session;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/"
})
class SoapSessionExchangeWebTest {

    private static final String CSRF_HEADER = "X-CSRF-TOKEN";
    private static final Pattern CSRF_VALUE = Pattern.compile("\"token\":\"([^\"]+)\"");
    private static final String CALCULATION = "{\"a\":\"1\",\"b\":\"2\",\"operator\":\"add\"}";

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private TokenExchangeClient tokenExchangeClient;

    @MockitoBean
    private ReplyConsumer replyConsumer;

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
    void calculatorCallExchangesTheBffSessionToken() throws Exception {
        when(tokenExchangeClient.exchangeForBackend("access-1")).thenReturn("backend-token");

        mockMvc.perform(post("/api/calculate")
                        .session(session)
                        .header(CSRF_HEADER, csrfValue(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                // The backend is unreachable in the test; the exchange happened first.
                .andExpect(status().isServiceUnavailable());

        verify(tokenExchangeClient).exchangeForBackend("access-1");
    }

    @Test
    void calculatorCallWithoutSessionIsRejectedWith401() throws Exception {
        MockHttpSession anonymous = new MockHttpSession();

        mockMvc.perform(post("/api/calculate")
                        .session(anonymous)
                        .header(CSRF_HEADER, csrfValue(anonymous))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CALCULATION))
                .andExpect(status().isUnauthorized());
    }

    private String csrfValue(MockHttpSession httpSession) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/csrf").session(httpSession))
                .andExpect(status().isOk())
                .andReturn();
        Matcher matcher = CSRF_VALUE.matcher(result.getResponse().getContentAsString());
        if (!matcher.find()) {
            throw new IllegalStateException("No CSRF token in the response");
        }
        return matcher.group(1);
    }
}
