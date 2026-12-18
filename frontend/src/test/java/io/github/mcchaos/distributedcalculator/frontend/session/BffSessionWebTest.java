package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

/**
 * Server half of VC-10 and VC-11: CSRF protection of the session endpoints,
 * RP-initiated logout redirect and session destruction.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-bff;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/"
})
class BffSessionWebTest {

    private static final String CSRF_HEADER = "X-CSRF-TOKEN";
    private static final Pattern CSRF_VALUE = Pattern.compile("\"token\":\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext context;

    @org.springframework.beans.factory.annotation.Value("${server.servlet.session.cookie.http-only}")
    private boolean cookieHttpOnly;

    @org.springframework.beans.factory.annotation.Value("${server.servlet.session.cookie.secure}")
    private boolean cookieSecure;

    @org.springframework.beans.factory.annotation.Value("${server.servlet.session.cookie.same-site}")
    private String cookieSameSite;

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
    void sessionCookieIsHttpOnlySecureAndSameSiteLax() {
        assertThat(cookieHttpOnly).isTrue();
        assertThat(cookieSecure).isTrue();
        assertThat(cookieSameSite).isEqualTo("lax");
    }

    @Test
    void sessionStatusShowsTheSignedInSubject() throws Exception {
        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("user-1"));
    }

    @Test
    void expiredBffSessionIsRejectedWithUnauthorizedAndNotServed() throws Exception {
        BffSession bffSession =
                (BffSession) session.getAttribute(BffSessionService.SESSION_ATTRIBUTE);
        bffSession.recordActivity(
                Instant.now().minusSeconds(SessionPolicy.IDLE_SESSION_LIFETIME.getSeconds() + 1));

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isUnauthorized())
                // The controller must not answer: no session JSON on the wire.
                .andExpect(content().string(""));

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void invalidatedSessionIsRejectedWithUnauthorizedAndNotServed() throws Exception {
        // A container may still hand out the session object after it was
        // invalidated (concurrent logout, expiry). The filter must end the
        // request with 401 instead of a 500 or of continuing with the
        // SecurityContext loaded from the dead session.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                Instant.now(), Instant.now().plusSeconds(3600), "refresh-1", "id-1",
                Instant.now(), Instant.now()));
        servletSession.invalidate();
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public HttpSession getSession(boolean create) {
                return servletSession;
            }
        };
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();
        FilterChain chain = (req, res) -> continued.set(true);

        BffSessionService service = new BffSessionService(
                new SessionPolicy(),
                token -> {
                    throw new AssertionError("must not refresh");
                },
                Clock.systemUTC());
        new BffSessionFilter(service).doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(
                HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(continued)
                .as("the request must not continue with the dead session")
                .isFalse();
    }

    @Test
    void logoutWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/logout").session(session))
                .andExpect(status().isForbidden());
        assertThat(session.isInvalid()).isFalse();
    }

    @Test
    void crossSitePostDoesNotRideTheSession() throws Exception {
        mockMvc.perform(post("/api/calculate").session(session)
                        .contentType("application/json")
                        .content("{\"left\":\"1\",\"operator\":\"+\",\"right\":\"2\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutEndsTheSessionAndRedirectsToRpInitiatedLogout() throws Exception {
        String csrfValue = csrfValue();

        MvcResult result = mockMvc.perform(post("/logout")
                        .session(session)
                        .header(CSRF_HEADER, csrfValue))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", Matchers.allOf(
                        Matchers.containsString("https://localhost:8443/auth/v1/oidc/logout"),
                        Matchers.containsString("id_token_hint=id-1"),
                        Matchers.containsString(
                                "post_logout_redirect_uri=https://localhost:8443/"))))
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).contains("id_token_hint=id-1");
        assertThat(session.isInvalid()).isTrue();
    }

    private String csrfValue() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        Matcher matcher = CSRF_VALUE.matcher(result.getResponse().getContentAsString());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
}
