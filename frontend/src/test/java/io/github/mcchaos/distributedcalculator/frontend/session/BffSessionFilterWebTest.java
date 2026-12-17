package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

/**
 * The BFF session filter over the real {@link BffSessionService}: a refresh
 * that ends the session while the IdP call is in flight must reject the
 * request, an active session must reach the controller.
 *
 * <p>{@link BffSessionService} is the real bean: only {@link TokenRefreshClient}
 * (the IdP call) and {@link SessionController} (to observe whether it is
 * reached) are mocked. The invalidation in the negative case therefore arises
 * from the real refresh path of {@code ensureFresh} and not from a stubbed
 * service state.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-bff-filter;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/"
})
class BffSessionFilterWebTest {

    private static final long ACCESS_TOKEN_LIFETIME_SECONDS = 3600;
    private static final long PROACTIVE_REFRESH_AGE_SECONDS = 1800;

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private TokenRefreshClient refreshClient;

    @MockitoBean
    private SessionController sessionController;

    private MockMvc mockMvc;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context))
                .build();
        session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("user-1", null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")))));
    }

    @Test
    void sessionInvalidatedByTheRefreshIsRejectedWithUnauthorizedAndNotServed()
            throws Exception {
        Instant now = Instant.now();
        // The access token is old enough for the proactive refresh, so
        // ensureFresh really calls the IdP.
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                now.minusSeconds(PROACTIVE_REFRESH_AGE_SECONDS), now.plusSeconds(600),
                "refresh-1", "id-1", now, now));
        when(refreshClient.refresh("refresh-1")).thenAnswer(invocation -> {
            // The session ends while the IdP call is in flight (concurrent
            // logout, expiry). After the call ensureFresh re-reads the record
            // under the session lock and finds it gone: it reports ABSENT.
            session.invalidate();
            // A readable token with the unchanged role set: without the
            // invalidation this refresh would be adopted (REFRESHED -> 200).
            // So the 401 below can only come from the missing record (ABSENT),
            // not from the role-change path that destroys the session.
            return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                    now, now.plusSeconds(ACCESS_TOKEN_LIFETIME_SECONDS));
        });

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isUnauthorized())
                // The controller must not answer: no session JSON on the wire.
                .andExpect(content().string(""));

        verify(refreshClient).refresh("refresh-1");
        verify(sessionController, never()).session(any(HttpServletRequest.class));
    }

    @Test
    void activeSessionIsServedByTheController() throws Exception {
        // Positive control: without it a filter that rejects every request
        // would pass the negative test above.
        Instant now = Instant.now();
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                now, now.plusSeconds(ACCESS_TOKEN_LIFETIME_SECONDS),
                "refresh-1", "id-1", now, now));
        when(sessionController.session(any(HttpServletRequest.class)))
                .thenReturn(ResponseEntity.ok(
                        new SessionController.SessionResponse("user-1", List.of("ROLE_USER"))));

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("user-1"));

        verify(sessionController).session(any(HttpServletRequest.class));
        verify(refreshClient, never()).refresh(any());
    }

    @Test
    void refreshedSessionIsServedByTheController() throws Exception {
        // REFRESHED -> true: a successful refresh must not reject the request.
        Instant now = Instant.now();
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                now.minusSeconds(PROACTIVE_REFRESH_AGE_SECONDS), now.plusSeconds(600),
                "refresh-1", "id-1", now, now));
        when(refreshClient.refresh("refresh-1")).thenReturn(new TokenResponse(
                accessTokenWithRoles("user"), "refresh-2", null,
                now, now.plusSeconds(ACCESS_TOKEN_LIFETIME_SECONDS)));
        when(sessionController.session(any(HttpServletRequest.class)))
                .thenReturn(ResponseEntity.ok(
                        new SessionController.SessionResponse("user-1", List.of("ROLE_USER"))));

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject").value("user-1"));

        verify(refreshClient).refresh("refresh-1");
        verify(sessionController).session(any(HttpServletRequest.class));
    }

    @Test
    void replacedSessionIsRejectedWithUnauthorizedAndNotServed() throws Exception {
        // REPLACED -> false: a session replaced by another login must reject the
        // request with 401 but must not invalidate the HttpSession (the new
        // login's session must survive).
        Instant now = Instant.now();
        BffSession replacedSession = new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                now.minusSeconds(PROACTIVE_REFRESH_AGE_SECONDS), now.plusSeconds(600),
                "refresh-1", "id-1", now, now);
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacedSession);

        // The IdP call succeeds with valid tokens, but the session was replaced
        // during the call. We simulate this by making ensureFresh return REPLACED.
        // Since we're testing the filter with the real BffSessionService, we use
        // a TokenRefreshClient that causes a replacement to be detected.
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);
        when(refreshClient.refresh("refresh-1")).thenAnswer(invocation -> {
            // The replacement happens during the IdP call
            session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacement);
            return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                    now, now.plusSeconds(ACCESS_TOKEN_LIFETIME_SECONDS));
        });

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(""));

        verify(refreshClient).refresh("refresh-1");
        verify(sessionController, never()).session(any(HttpServletRequest.class));
        // The session must not be invalidated - the replacement must survive
        assertThat(session.isInvalid()).as("a replaced session must not be invalidated").isFalse();
    }

    /** A JWT-shaped access token whose payload carries the given {@code roles}. */
    private static String accessTokenWithRoles(String... roles) {
        String header = base64Url("{\"alg\":\"none\"}");
        String payload = base64Url("{\"roles\":[\"" + String.join("\",\"", roles) + "\"]}");
        return header + "." + payload + ".signature";
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
