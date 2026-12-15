package io.github.mcchaos.distributedcalculator.frontend.soap;

/**
 * Supplies the signed-in user's current access token for the token exchange.
 *
 * <p>The BFF session (TASK-34.7.6.1) is the browser-side source of this token;
 * the bearer path of the REST API is the non-browser source. Implementations
 * must never return a service token.</p>
 */
@FunctionalInterface
public interface UserTokenProvider {

    /**
     * @return the user access token, never blank
     * @throws TokenExchangeException if no user token is available
     */
    String currentUserToken();
}
