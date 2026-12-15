package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.mcchaos.distributedcalculator.frontend.session.BffSession;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Browser-session path: BFF session token to exchange to SOAP interceptor.
 *
 * <p>Proves AC1 of TASK-34.7.5.6 for the browser path: the user token comes
 * from the server-side BFF session, is exchanged, and only the exchanged token
 * is put on the wire. Without a session the call is rejected.</p>
 */
class BrowserSessionTokenExchangeTest {

    private final TokenExchangeClient tokenExchangeClient = mock(TokenExchangeClient.class);
    private final SecurityContextUserTokenProvider userTokenProvider =
            new SecurityContextUserTokenProvider();
    private final BackendTokenInterceptor interceptor =
            new BackendTokenInterceptor(userTokenProvider, tokenExchangeClient);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void exchangesTheTokenOfTheBrowserSession() {
        bindSessionWithToken("session-user-token");
        when(tokenExchangeClient.exchangeForBackend("session-user-token")).thenReturn("backend-token");

        assertThat(interceptor.authorizationHeader()).isEqualTo("Bearer backend-token");
        verify(tokenExchangeClient).exchangeForBackend("session-user-token");
    }

    @Test
    void rejectsTheCallWithoutABrowserSession() {
        assertThatThrownBy(interceptor::authorizationHeader)
                .isInstanceOf(TokenExchangeException.class);
    }

    private static void bindSessionWithToken(String accessToken) {
        Instant now = Instant.now();
        BffSession bffSession = new BffSession(
                "user-1", List.of("ROLE_USER"), accessToken,
                now, now.plusSeconds(3600), "refresh-1", "id-1", now, now);
        MockHttpSession httpSession = new MockHttpSession();
        httpSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, bffSession);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(httpSession);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }
}
