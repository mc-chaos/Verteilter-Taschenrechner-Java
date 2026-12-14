package io.github.mcchaos.distributedcalculator.frontend.soap;

import org.springframework.stereotype.Component;

/**
 * Builds the {@code Authorization} header value for a calculator SOAP call.
 *
 * <p>Every call obtains the user token, exchanges it for a backend-audience
 * token and returns only that exchanged token. The original user token is
 * never returned and never put on the wire (FR-50, H4). Nothing is cached, so
 * each call gets a fresh short-lived token (VC-2).</p>
 */
@Component
public class BackendTokenInterceptor {

    static final String AUTHORIZATION = "Authorization";

    private final UserTokenProvider userTokenProvider;
    private final TokenExchangeClient tokenExchangeClient;

    public BackendTokenInterceptor(UserTokenProvider userTokenProvider,
                                   TokenExchangeClient tokenExchangeClient) {
        this.userTokenProvider = userTokenProvider;
        this.tokenExchangeClient = tokenExchangeClient;
    }

    /**
     * @return {@code Bearer <exchanged backend token>}
     * @throws TokenExchangeException if no user token or no exchanged token is available
     */
    public String authorizationHeader() {
        String userToken =
                userTokenProvider.currentUserToken();
        String backendToken =
                tokenExchangeClient.exchangeForBackend(userToken);
        return "Bearer " + backendToken;
    }
}
