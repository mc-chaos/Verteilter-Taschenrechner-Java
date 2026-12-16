package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

/**
 * Review F7 of TASK-78: the filter loads the BFF session, then the refresh path
 * of {@code ensureFresh} finds it gone ({@code loadOrGone}) and answers
 * {@code ABSENT}. The request must not continue with the SecurityContext that
 * was loaded from the now invalidated session.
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

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private BffSessionService sessions;

    @MockitoBean
    private SessionController sessionController;

    private MockMvc mockMvc;
    private MockHttpSession session;
    private BffSession bffSession;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new DelegatingFilterProxy("springSecurityFilterChain", context))
                .build();
        Instant now = Instant.now();
        bffSession = new BffSession("user-1", List.of("ROLE_USER"), "access-1",
                now, now.plusSeconds(3600), "refresh-1", "id-1", now, now);
        session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("user-1", null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")))));
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, bffSession);
    }

    @Test
    void sessionInvalidatedDuringEnsureFreshIsRejectedWithUnauthorizedAndNotServed()
            throws Exception {
        // The filter still sees the session, but by the time ensureFresh re-reads
        // it after the IdP call it is gone: the service reports ABSENT.
        when(sessions.load(session)).thenReturn(bffSession);
        when(sessions.ensureFresh(session)).thenReturn(BffSessionService.State.ABSENT);

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isUnauthorized())
                // The controller must not answer: no session JSON on the wire.
                .andExpect(content().string(""));

        verify(sessionController, never()).session(any(HttpServletRequest.class));
    }
}
