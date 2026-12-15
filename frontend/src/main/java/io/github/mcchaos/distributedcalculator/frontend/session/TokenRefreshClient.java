package io.github.mcchaos.distributedcalculator.frontend.session;

/** Server-side refresh-token grant against the IdP token endpoint. */
@FunctionalInterface
public interface TokenRefreshClient {

    /**
     * @param refreshToken the refresh token held in the BFF session
     * @return the refreshed tokens
     * @throws RefreshFailedException if the IdP refuses the refresh
     */
    TokenResponse refresh(String refreshToken);
}
