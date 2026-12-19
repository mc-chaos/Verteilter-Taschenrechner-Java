package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

/**
 * TASK-128: a failed refresh of the BFF session must lead the browser to the
 * login page with a return URL instead of answering a bare 401; the role
 * detection stays fail-closed, so an access token that is not a readable JWT
 * never grants roles.
 *
 * <p>Contract under test:</p>
 * <ul>
 *   <li>A browser request (not {@code /api/}) whose refresh fails answers a
 *   redirect (3xx) whose {@code Location} names the login entry point
 *   ({@code /oauth2/authorization/rauthy}) and carries the originally
 *   requested URL as a return URL.</li>
 *   <li>{@code /api/} requests keep the JSON-friendly 401; the WebUI signs out
 *   on that status.</li>
 *   <li>An unreadable (non-JWT) access token returned by the IdP is treated as
 *   a role change: the session ends and nothing is served, never the stale
 *   roles.</li>
 * </ul>
 *
 * <p>{@link BffSessionService} is the real bean; only the IdP call
 * ({@link TokenRefreshClient}) and {@link SessionController} (to observe
 * whether the request was served) are mocked, so the redirect arises from the
 * real refresh path.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:frontend-bff-redirect;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "management.health.jms.enabled=false",
        "management.tracing.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://localhost:8443/auth/v1/"
})
class BffSessionRefreshRedirectTest {

    private static final String LOGIN_ENTRY_POINT = "/oauth2/authorization/rauthy";
    private static final String PROTECTED_PAGE = "/dashboard";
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
        Instant now = Instant.now();
        session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("user-1", null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER")))));
        // Old enough for the proactive refresh, so ensureFresh really calls the
        // IdP; the refresh token is present.
        session.setAttribute(BffSessionService.SESSION_ATTRIBUTE, new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                now.minusSeconds(PROACTIVE_REFRESH_AGE_SECONDS), now.plusSeconds(600),
                "refresh-1", "id-1", now, now));
    }

    @Test
    void refusedRefreshRedirectsToLoginWithTheReturnUrl() throws Exception {
        // The IdP refuses the grant with 401: the refresh token is dead and
        // only a new sign-in helps. Modelled as the real client reports it - a
        // RefreshFailedException around the 401 response of the token endpoint.
        when(refreshClient.refresh("refresh-1")).thenThrow(new RefreshFailedException(
                "Refresh token grant refused",
                HttpClientErrorException.create(
                        HttpStatus.UNAUTHORIZED, "401 Unauthorized", HttpHeaders.EMPTY,
                        "{\"error\":\"invalid_grant\",\"error_description\":\"Token is not active\"}"
                                .getBytes(StandardCharsets.UTF_8),
                        StandardCharsets.UTF_8)));

        MvcResult result = mockMvc.perform(get(PROTECTED_PAGE).session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertLoginRedirectCarriesReturnUrl(result, PROTECTED_PAGE);
        verify(refreshClient).refresh("refresh-1");
        verify(sessionController, never()).session(any(HttpServletRequest.class));
    }

    @Test
    void unreadableAccessTokenAfterRefreshRedirectsAndGrantsNoRoles() throws Exception {
        Instant now = Instant.now();
        // The IdP answers with a token that is not a readable JWT. It carries
        // no role information, so it must never be adopted: treating it as
        // "unchanged" would keep the stale ROLE_USER in the session.
        when(refreshClient.refresh("refresh-1")).thenReturn(new TokenResponse(
                "opaque-access-token", "refresh-2", null,
                now, now.plusSeconds(ACCESS_TOKEN_LIFETIME_SECONDS)));

        MvcResult result = mockMvc.perform(get(PROTECTED_PAGE).session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertLoginRedirectCarriesReturnUrl(result, PROTECTED_PAGE);
        assertThat(session.isInvalid())
                .as("an unreadable access token must fail closed: the session ends, no stale role survives")
                .isTrue();
        verify(sessionController, never()).session(any(HttpServletRequest.class));
    }

    /**
     * The redirect goes to the login entry point and preserves the requested
     * URL as return URL. The parameter name is free; the URL is checked in the
     * decoded {@code Location}, so plain and percent-encoded carriage both
     * count, and a bare login redirect without a return URL fails.
     */
    private static void assertLoginRedirectCarriesReturnUrl(MvcResult result, String requestedPath) {
        String location = result.getResponse().getRedirectedUrl();
        assertThat(location).as("a failed refresh must redirect, not answer a bare status").isNotNull();
        String decoded = URLDecoder.decode(location, StandardCharsets.UTF_8);
        assertThat(decoded)
                .as("the redirect must lead to the login entry point, was: %s", location)
                .contains(LOGIN_ENTRY_POINT);
        assertThat(decoded)
                .as("the redirect must carry the return URL %s, was: %s", requestedPath, location)
                .contains(requestedPath);
    }
}
