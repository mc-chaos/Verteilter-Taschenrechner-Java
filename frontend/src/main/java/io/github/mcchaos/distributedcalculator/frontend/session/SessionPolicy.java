package io.github.mcchaos.distributedcalculator.frontend.session;

import java.time.Duration;
import java.time.Instant;

/**
 * Numeric BFF session clocks of the fine concept (section 2, S10).
 *
 * <p>Proactive refresh at 1800 s access-token age, on-demand refresh when
 * less than 300 s remain, a rolling 7200 s refresh-token window, a sliding
 * 3600 s idle window and two absolute 28800 s bounds (BFF session and IdP
 * session). A successful refresh restarts the refresh and idle windows but
 * never the absolute bounds.</p>
 */
public final class SessionPolicy {

    public static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofSeconds(3600);
    public static final Duration PROACTIVE_REFRESH_AGE = Duration.ofSeconds(1800);
    public static final Duration ON_DEMAND_REMAINING = Duration.ofSeconds(300);
    public static final Duration REFRESH_TOKEN_LIFETIME = Duration.ofSeconds(7200);
    public static final Duration ABSOLUTE_SESSION_LIFETIME = Duration.ofSeconds(28800);
    public static final Duration IDLE_SESSION_LIFETIME = Duration.ofSeconds(3600);

    /** Why a refresh is due, if at all. */
    public enum RefreshReason {
        NONE,
        PROACTIVE,
        ON_DEMAND
    }

    /** The bound that ends the session, if any. */
    public enum Bound {
        NONE,
        BFF_ABSOLUTE,
        IDP_ABSOLUTE,
        IDLE,
        REFRESH_TOKEN
    }

    public RefreshReason refreshReason(BffSession session, Instant now) {
        Duration remaining = Duration.between(now, session.accessTokenExpiresAt());
        if (remaining.compareTo(ON_DEMAND_REMAINING) < 0) {
            return RefreshReason.ON_DEMAND;
        }
        Duration age = Duration.between(session.accessTokenIssuedAt(), now);
        if (age.compareTo(PROACTIVE_REFRESH_AGE) >= 0) {
            return RefreshReason.PROACTIVE;
        }
        return RefreshReason.NONE;
    }

    public Bound boundReached(BffSession session, Instant now) {
        if (!now.isBefore(session.bffSessionStartedAt().plus(ABSOLUTE_SESSION_LIFETIME))) {
            return Bound.BFF_ABSOLUTE;
        }
        if (!now.isBefore(session.idpSessionStartedAt().plus(ABSOLUTE_SESSION_LIFETIME))) {
            return Bound.IDP_ABSOLUTE;
        }
        if (!now.isBefore(session.lastAccessAt().plus(IDLE_SESSION_LIFETIME))) {
            return Bound.IDLE;
        }
        if (!now.isBefore(session.refreshTokenIssuedAt().plus(REFRESH_TOKEN_LIFETIME))) {
            return Bound.REFRESH_TOKEN;
        }
        return Bound.NONE;
    }

    public boolean canRefresh(BffSession session, Instant now) {
        return boundReached(session, now) == Bound.NONE;
    }

    public void recordActivity(BffSession session, Instant now) {
        session.recordActivity(now);
    }

    public void recordRefresh(BffSession session, Instant now) {
        session.recordRefresh(now);
    }
}
