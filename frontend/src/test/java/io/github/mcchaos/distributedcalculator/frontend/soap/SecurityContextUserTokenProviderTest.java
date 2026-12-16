package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

class SecurityContextUserTokenProviderTest {

    private final SecurityContextUserTokenProvider provider = new SecurityContextUserTokenProvider();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void returnsTheBearerTokenOfTheAuthenticatedRequest() {
        Jwt jwt = Jwt.withTokenValue("user-token")
                .header("alg", "none")
                .claim("sub", "user")
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        assertThat(provider.currentUserToken()).isEqualTo("user-token");
    }

    @Test
    void rejectsRequestsWithoutAUserToken() {
        assertThatThrownBy(provider::currentUserToken)
                .isInstanceOf(TokenExchangeException.class);
    }

    /**
     * An invalidated session is gone, not an error.
     *
     * <p>Semantics derived from {@code BffSessionService.load}: a container-side
     * or concurrent logout makes every read of the session throw
     * {@link IllegalStateException}, and the session service deliberately reports
     * that as an absent session instead of propagating it. The provider must do
     * the same: an unreadable session holds no access token, so it fails with its
     * defined {@link TokenExchangeException} (the contract of
     * {@link UserTokenProvider}) instead of letting the raw
     * {@link IllegalStateException} escape.</p>
     */
    @Test
    void treatsAnInvalidatedSessionAsAbsentInsteadOfFailingWithIllegalState() {
        // A real invalidated session rejects getAttribute with
        // IllegalStateException; MockHttpServletRequest.getSession(false)
        // would drop a MockHttpSession in that state, so the session is a
        // mock that stays reachable and throws on the attribute read.
        HttpSession invalidatedSession = mock(HttpSession.class);
        when(invalidatedSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenThrow(new IllegalStateException("The session has already been invalidated"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(invalidatedSession);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThatThrownBy(provider::currentUserToken)
                .as("an invalidated session must not surface as an uncaught IllegalStateException")
                .isInstanceOf(TokenExchangeException.class)
                .hasMessage("No user access token in the security context");
        // Proves the session read was actually attempted (and its
        // IllegalStateException handled), not that the provider skipped it.
        verify(invalidatedSession).getAttribute(BffSessionService.SESSION_ATTRIBUTE);
    }
}
