package io.github.mcchaos.distributedcalculator.frontend.session;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/**
 * Server-side BFF session record.
 *
 * <p>It holds the tokens, the mapped authorities and the three clocks of the
 * session. It is stored only in the server-side {@code HttpSession}; the
 * browser receives an opaque session cookie and never any token.</p>
 */
public final class BffSession implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String subject;
    private final List<String> roles;
    private final Instant bffSessionStartedAt;
    private final Instant idpSessionStartedAt;

    /**
     * The mutable token and clock fields are written under the BFF session
     * lock but read from other threads without it (token providers, logout,
     * OTLP minting), so each is {@code volatile} for visibility.
     */
    private volatile String accessToken;
    private volatile String refreshToken;
    private volatile String idToken;
    private volatile Instant accessTokenIssuedAt;
    private volatile Instant accessTokenExpiresAt;
    private volatile Instant refreshTokenIssuedAt;
    private volatile Instant lastAccessAt;

    public BffSession(String subject,
                      List<String> roles,
                      String accessToken,
                      Instant accessTokenIssuedAt,
                      Instant accessTokenExpiresAt,
                      String refreshToken,
                      String idToken,
                      Instant idpSessionStartedAt,
                      Instant now) {
        this.subject = subject;
        this.roles = List.copyOf(roles);
        this.accessToken =
                accessToken;
        this.accessTokenIssuedAt = accessTokenIssuedAt;
        this.accessTokenExpiresAt = accessTokenExpiresAt;
        this.refreshToken =
                refreshToken;
        this.idToken =
                idToken;
        this.idpSessionStartedAt = idpSessionStartedAt;
        this.bffSessionStartedAt = now;
        this.refreshTokenIssuedAt = now;
        this.lastAccessAt = now;
    }

    public String subject() {
        return subject;
    }

    public List<String> roles() {
        return roles;
    }

    public String accessToken() {
        return accessToken;
    }

    public String refreshToken() {
        return refreshToken;
    }

    public String idToken() {
        return idToken;
    }

    public Instant accessTokenIssuedAt() {
        return accessTokenIssuedAt;
    }

    public Instant accessTokenExpiresAt() {
        return accessTokenExpiresAt;
    }

    public Instant refreshTokenIssuedAt() {
        return refreshTokenIssuedAt;
    }

    public Instant bffSessionStartedAt() {
        return bffSessionStartedAt;
    }

    public Instant idpSessionStartedAt() {
        return idpSessionStartedAt;
    }

    public Instant lastAccessAt() {
        return lastAccessAt;
    }

    void applyRefresh(String newAccessToken,
                      Instant newAccessTokenIssuedAt,
                      Instant newAccessTokenExpiresAt,
                      String newRefreshToken,
                      String newIdToken) {
        this.accessToken =
                newAccessToken;
        this.accessTokenIssuedAt = newAccessTokenIssuedAt;
        this.accessTokenExpiresAt = newAccessTokenExpiresAt;
        if (newRefreshToken != null && !newRefreshToken.isBlank()) {
            this.refreshToken =
                    newRefreshToken;
        }
        if (newIdToken != null && !newIdToken.isBlank()) {
            this.idToken =
                    newIdToken;
        }
    }

    void recordActivity(Instant now) {
        this.lastAccessAt = now;
    }

    void recordRefresh(Instant now) {
        this.refreshTokenIssuedAt = now;
        this.lastAccessAt = now;
    }
}
