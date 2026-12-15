package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class SessionPolicyTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");

    private final SessionPolicy policy = new SessionPolicy();

    private BffSession session(Instant now) {
        return new BffSession(
                "user-1",
                List.of("ROLE_USER"),
                "access-1",
                now,
                now.plusSeconds(3600),
                "refresh-1",
                "id-1",
                now,
                now);
    }

    @Test
    void refreshIsNotDueBeforeHalfLife() {
        BffSession session = session(START);
        assertThat(policy.refreshReason(session, START.plusSeconds(1799)))
                .isEqualTo(SessionPolicy.RefreshReason.NONE);
    }

    @Test
    void refreshIsProactiveAtHalfLife() {
        BffSession session = session(START);
        assertThat(policy.refreshReason(session, START.plusSeconds(1800)))
                .isEqualTo(SessionPolicy.RefreshReason.PROACTIVE);
    }

    @Test
    void refreshIsOnDemandWhenLessThanThreeHundredSecondsRemain() {
        BffSession session = session(START);
        assertThat(policy.refreshReason(session, START.plusSeconds(3300)))
                .isEqualTo(SessionPolicy.RefreshReason.PROACTIVE);
        assertThat(policy.refreshReason(session, START.plusSeconds(3301)))
                .isEqualTo(SessionPolicy.RefreshReason.ON_DEMAND);
    }

    @Test
    void exactlyThreeHundredSecondsRemainingIsNotOnDemand() {
        BffSession session = session(START);
        assertThat(policy.refreshReason(session, START.plusSeconds(3300)))
                .isEqualTo(SessionPolicy.RefreshReason.PROACTIVE);
    }

    @Test
    void idleBoundEndsTheSession() {
        BffSession session = session(START);
        assertThat(policy.boundReached(session, START.plusSeconds(3599)))
                .isEqualTo(SessionPolicy.Bound.NONE);
        assertThat(policy.boundReached(session, START.plusSeconds(3600)))
                .isEqualTo(SessionPolicy.Bound.IDLE);
    }

    @Test
    void refreshTokenBoundEndsTheSession() {
        BffSession session = session(START);
        Instant now = START.plusSeconds(7200);
        // Keep the sliding idle window open so the refresh window is the bound under test.
        policy.recordActivity(session, now.minusSeconds(10));
        assertThat(policy.boundReached(session, now.minusSeconds(1)))
                .isEqualTo(SessionPolicy.Bound.NONE);
        assertThat(policy.boundReached(session, now))
                .isEqualTo(SessionPolicy.Bound.REFRESH_TOKEN);
    }

    @Test
    void absoluteBffBoundWinsOverRollingWindows() {
        BffSession session = session(START);
        Instant late = START.plusSeconds(28799);
        policy.recordActivity(session, late.minusSeconds(10));
        policy.recordRefresh(session, late.minusSeconds(10));
        assertThat(policy.boundReached(session, late)).isEqualTo(SessionPolicy.Bound.NONE);
        assertThat(policy.boundReached(session, START.plusSeconds(28800)))
                .isEqualTo(SessionPolicy.Bound.BFF_ABSOLUTE);
    }

    @Test
    void absoluteIdpBoundIsIndependentOfTheBffStart() {
        BffSession session = session(START);
        // The IdP session started one hour before the BFF session.
        BffSession earlierIdp = new BffSession(
                "user-1", List.of("ROLE_USER"), "access", START, START.plusSeconds(3600),
                "refresh", "id", START.minusSeconds(3600), START);
        policy.recordActivity(earlierIdp, START.plusSeconds(25190));
        policy.recordRefresh(earlierIdp, START.plusSeconds(25190));
        policy.recordActivity(session, START.plusSeconds(25190));
        policy.recordRefresh(session, START.plusSeconds(25190));
        assertThat(policy.boundReached(earlierIdp, START.plusSeconds(25199)))
                .isEqualTo(SessionPolicy.Bound.NONE);
        assertThat(policy.boundReached(earlierIdp, START.plusSeconds(25200)))
                .isEqualTo(SessionPolicy.Bound.IDP_ABSOLUTE);
        assertThat(policy.boundReached(session, START.plusSeconds(25200)))
                .isEqualTo(SessionPolicy.Bound.NONE);
    }

    @Test
    void refreshRestartsRollingWindowsButNotAbsoluteBound() {
        BffSession session = session(START);
        Instant refreshAt = START.plusSeconds(7200);
        policy.recordRefresh(session, refreshAt);

        assertThat(session.refreshTokenIssuedAt()).isEqualTo(refreshAt);
        assertThat(session.lastAccessAt()).isEqualTo(refreshAt);
        assertThat(session.bffSessionStartedAt()).isEqualTo(START);
        assertThat(session.idpSessionStartedAt()).isEqualTo(START);
        assertThat(policy.boundReached(session, refreshAt.plusSeconds(3599)))
                .isEqualTo(SessionPolicy.Bound.NONE);
        assertThat(policy.boundReached(session, START.plusSeconds(28800)))
                .isEqualTo(SessionPolicy.Bound.BFF_ABSOLUTE);
    }
}
