package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class BffSessionServiceTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");

    private final SessionPolicy policy = new SessionPolicy();
    private final HttpSession httpSession = mock(HttpSession.class);

    private BffSession session(Instant idpStart) {
        return session(idpStart, "id-1");
    }

    private BffSession session(Instant idpStart, String idToken) {
        return new BffSession(
                "user-1", List.of("ROLE_USER"), "access-1",
                START, START.plusSeconds(3600), "refresh-1", idToken, idpStart, START);
    }

    private BffSessionService service(Instant now, TokenRefreshClient client) {
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenReturn(new BffSession(
                        "user-1", List.of("ROLE_USER"), "access-1",
                        START, START.plusSeconds(3600), "refresh-1", "id-1", START, START));
        return new BffSessionService(policy, client,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void absentSessionIsReported() {
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE)).thenReturn(null);
        BffSessionService service = new BffSessionService(
                policy, token -> {
                    throw new AssertionError("must not refresh");
                }, Clock.fixed(START, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.ABSENT);
    }

    @Test
    void activeSessionRecordsActivity() {
        BffSessionService service = service(START.plusSeconds(10), token -> {
            throw new AssertionError("must not refresh");
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.ACTIVE);
        BffSession stored = (BffSession) httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE);
        assertThat(stored.lastAccessAt()).isEqualTo(START.plusSeconds(10));
        verify(httpSession, never()).invalidate();
    }

    @Test
    void proactiveRefreshRotatesTheTokenAndRestartsTheRollingWindows() {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    assertThat(token).isEqualTo("refresh-1");
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REFRESHED);
        assertThat(stored[0].accessToken()).isEqualTo(accessTokenWithRoles("user"));
        assertThat(stored[0].refreshToken()).isEqualTo("refresh-2");
        assertThat(stored[0].refreshTokenIssuedAt()).isEqualTo(now);
        assertThat(stored[0].lastAccessAt()).isEqualTo(now);
        assertThat(stored[0].bffSessionStartedAt()).isEqualTo(START);
        verify(httpSession, never()).invalidate();
    }

    @Test
    void roleChangeOnRefreshDestroysTheSession() {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> new TokenResponse(accessTokenWithRoles("admin"), "refresh-2", null,
                        now, now.plusSeconds(3600)),
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
        // The rotated token must not be applied: the session is gone.
        assertThat(stored[0].accessToken()).isEqualTo("access-1");
    }

    @Test
    void unchangedRolesOnRefreshKeepTheSession() {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                        now, now.plusSeconds(3600)),
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REFRESHED);
        verify(httpSession, never()).invalidate();
        assertThat(stored[0].accessToken()).isEqualTo(accessTokenWithRoles("user"));
    }

    @Test
    void unchangedReadableAccessTokenIsNotAChange() {
        assertThat(BffSessionService.rolesChanged(session(START), accessTokenWithRoles("user")))
                .isFalse();
    }

    @Test
    void opaqueAccessTokenIsTreatedAsAChange() {
        // An unreadable token carries no role information. Treating it as
        // unchanged would keep stale roles in the session, so it must fail
        // closed and count as a role change.
        assertThat(BffSessionService.rolesChanged(session(START), "opaque-access-token"))
                .isTrue();
    }

    @Test
    void jweAccessTokenIsTreatedAsAChange() {
        // A JWE has five parts; its second part is not a readable JWT payload.
        String jwe = "eyJhbGciOiJSU0EtT0FFUCJ9."
                + base64Url("not-a-json-payload") + ".iv.ciphertext.tag";

        assertThat(BffSessionService.rolesChanged(session(START), jwe)).isTrue();
    }

    @Test
    void emptyPayloadSegmentIsTreatedAsAChange() {
        // An empty payload carries no role information and must not throw:
        // it fails closed like any other unreadable token.
        assertThat(BffSessionService.rolesChanged(session(START), "header..signature")).isTrue();
        assertThat(BffSessionService.rolesChanged(session(START), "a..c")).isTrue();
    }

    @Test
    void refusedRefreshDestroysTheSession() {
        BffSessionService service = service(START.plusSeconds(1800), token -> {
            throw new RefreshFailedException("invalid_grant", null);
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
    }

    @Test
    void idleBoundDestroysTheSessionWithoutRefresh() {
        AtomicReference<Boolean> refreshed = new AtomicReference<>(false);
        BffSessionService service = service(START.plusSeconds(3600), token -> {
            refreshed.set(true);
            return new TokenResponse("access-2", "refresh-2", null,
                    START.plusSeconds(3600), START.plusSeconds(7200));
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        assertThat(refreshed.get()).isFalse();
        verify(httpSession).invalidate();
    }

    @Test
    void refreshTokenBoundDestroysTheSessionWithoutRefresh() {
        AtomicReference<Boolean> refreshed = new AtomicReference<>(false);
        BffSessionService service = service(START.plusSeconds(7200), token -> {
            refreshed.set(true);
            return new TokenResponse("access-2", "refresh-2", null,
                    START.plusSeconds(7200), START.plusSeconds(10800));
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        assertThat(refreshed.get()).isFalse();
        verify(httpSession).invalidate();
    }

    @Test
    void absoluteIdpBoundDestroysTheSessionEvenAfterAFreshRefresh() {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START.minusSeconds(3600));
        Instant now = START.plusSeconds(25200);
        BffSessionService service = new BffSessionService(
                policy,
                token -> new TokenResponse("access-2", "refresh-2", null,
                        now, now.plusSeconds(3600)),
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
    }

    @Test
    void refreshWithIdTokenFromAnotherIssuerDestroysTheSession() {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START, idTokenWithIssuer("https://idp.example/auth/v1/"));
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> new TokenResponse(accessTokenWithRoles("user"), "refresh-2",
                        idTokenWithIssuer("https://evil.example/auth/v1/"),
                        now, now.plusSeconds(3600)),
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
        // The rotated token must not be adopted: the session is gone.
        assertThat(stored[0].accessToken()).isEqualTo("access-1");
    }

    @Test
    void refreshWithTheSameIdTokenIssuerKeepsTheSession() {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START, idTokenWithIssuer("https://idp.example/auth/v1/"));
        Instant now = START.plusSeconds(1800);
        BffSessionService service = new BffSessionService(
                policy,
                token -> new TokenResponse(accessTokenWithRoles("user"), "refresh-2",
                        idTokenWithIssuer("https://idp.example/auth/v1/"),
                        now, now.plusSeconds(3600)),
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REFRESHED);
        verify(httpSession, never()).invalidate();
        assertThat(stored[0].accessToken()).isEqualTo(accessTokenWithRoles("user"));
    }

    @Test
    void endSessionReturnsTheLogoutHintAndInvalidates() {
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE)).thenReturn(session(START));
        BffSessionService service = new BffSessionService(
                policy, token -> {
                    throw new AssertionError("must not refresh");
                }, Clock.fixed(START, ZoneOffset.UTC));

        assertThat(service.endSession(httpSession)).isEqualTo("id-1");
        verify(httpSession).invalidate();
    }

    /** A JWT-shaped access token whose payload carries the given {@code roles} claim. */
    private static String accessTokenWithRoles(String... roles) {
        String header = base64Url("{\"alg\":\"none\"}");
        String payload = base64Url("{\"roles\":[\"" + String.join("\",\"", roles) + "\"]}");
        return header + "." + payload + ".signature";
    }

    private static String base64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    /** A JWT-shaped id token whose payload carries the given {@code iss} claim. */
    private static String idTokenWithIssuer(String issuer) {
        String header = base64Url("{\"alg\":\"none\"}");
        String payload = base64Url("{\"iss\":\"" + issuer + "\"}");
        return header + "." + payload + ".signature";
    }
}
