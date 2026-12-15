package io.github.mcchaos.distributedcalculator.frontend.session;

import java.time.Instant;

/**
 * Tokens returned by the IdP token endpoint on a refresh.
 *
 * @param accessToken the new access token
 * @param refreshToken the rotated refresh token, may be {@code null}
 * @param idToken the id token, usually only present on the login response
 * @param accessTokenIssuedAt issue time of the access token
 * @param accessTokenExpiresAt expiry of the access token
 */
public record TokenResponse(String accessToken,
                            String refreshToken,
                            String idToken,
                            Instant accessTokenIssuedAt,
                            Instant accessTokenExpiresAt) {
}
