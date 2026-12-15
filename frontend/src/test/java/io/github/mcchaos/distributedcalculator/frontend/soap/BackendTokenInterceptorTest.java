package io.github.mcchaos.distributedcalculator.frontend.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class BackendTokenInterceptorTest {

    private final UserTokenProvider userTokenProvider = mock(UserTokenProvider.class);
    private final TokenExchangeClient tokenExchangeClient = mock(TokenExchangeClient.class);
    private final BackendTokenInterceptor interceptor =
            new BackendTokenInterceptor(userTokenProvider, tokenExchangeClient);

    @Test
    void sendsOnlyTheExchangedBackendToken() {
        when(userTokenProvider.currentUserToken()).thenReturn("user-token");
        when(tokenExchangeClient.exchangeForBackend("user-token")).thenReturn("backend-token");

        String header = interceptor.authorizationHeader();

        assertThat(header).isEqualTo("Bearer backend-token");
        assertThat(header).doesNotContain("user-token");
    }

    @Test
    void exchangesAgainForEveryCall() {
        when(userTokenProvider.currentUserToken()).thenReturn("user-token");
        when(tokenExchangeClient.exchangeForBackend("user-token")).thenReturn("backend-token");

        interceptor.authorizationHeader();
        interceptor.authorizationHeader();

        verify(tokenExchangeClient, times(2)).exchangeForBackend("user-token");
    }

    @Test
    void rejectsTheCallWhenTheExchangeFails() {
        when(userTokenProvider.currentUserToken()).thenReturn("user-token");
        when(tokenExchangeClient.exchangeForBackend("user-token"))
                .thenThrow(new TokenExchangeException("exchange failed"));

        assertThatThrownBy(interceptor::authorizationHeader)
                .isInstanceOf(TokenExchangeException.class);
    }

    @Test
    void rejectsTheCallWhenNoUserTokenIsAvailable() {
        when(userTokenProvider.currentUserToken())
                .thenThrow(new TokenExchangeException("no user token"));

        assertThatThrownBy(interceptor::authorizationHeader)
                .isInstanceOf(TokenExchangeException.class);
    }
}
