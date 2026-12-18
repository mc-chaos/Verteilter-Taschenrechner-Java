package io.github.mcchaos.distributedcalculator.frontend.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

class BffSessionServiceTest {

    private static final Instant START = Instant.parse("2026-12-14T08:00:00Z");

    private final SessionPolicy policy = new SessionPolicy();
    private final HttpSession httpSession = mock(HttpSession.class);
    private BffSessionService refreshService;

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
    void refreshAdoptsTheRotatedRefreshTokenSoTheOldOneIsNeverReused() {
        // The IdP rotates the refresh token on every grant. The session must
        // adopt the new credential: presenting the retired one again would be
        // refused by the IdP (reuse detection) and end the session.
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);

        List<String> presented = new ArrayList<>();
        Instant firstRefresh = START.plusSeconds(1800);
        BffSessionService first = new BffSessionService(
                policy,
                token -> {
                    presented.add(token);
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            firstRefresh, firstRefresh.plusSeconds(3600));
                },
                Clock.fixed(firstRefresh, ZoneOffset.UTC));
        assertThat(first.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REFRESHED);

        Instant secondRefresh = firstRefresh.plusSeconds(1800);
        BffSessionService second = new BffSessionService(
                policy,
                token -> {
                    presented.add(token);
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-3", null,
                            secondRefresh, secondRefresh.plusSeconds(3600));
                },
                Clock.fixed(secondRefresh, ZoneOffset.UTC));
        assertThat(second.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REFRESHED);

        assertThat(presented)
                .as("the second refresh must present the rotated token, not the retired one")
                .containsExactly("refresh-1", "refresh-2");
    }

    @Test
    void refreshResultIsDiscardedWhenANewLoginReplacedTheSession() {
        // A concurrent login installs a new session record while the IdP call
        // of the old one is still running. The rotated tokens belong to the
        // old session and must not overwrite the new one.
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    stored[0] = replacement;
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REPLACED);
        assertThat(stored[0]).isSameAs(replacement);
        assertThat(stored[0].accessToken()).isEqualTo("access-new");
        assertThat(stored[0].refreshToken()).isEqualTo("refresh-new");
        verify(httpSession, never()).invalidate();
    }

    @Test
    void refreshResultIsDiscardedWhenTheSameUserSignedInAgain() {
        // A re-login of the same user keeps the subject but installs a new
        // refresh token. The old refresh result must still be discarded: the
        // subject alone does not identify the session.
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-1", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    stored[0] = replacement;
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REPLACED);
        assertThat(stored[0]).isSameAs(replacement);
        assertThat(stored[0].accessToken()).isEqualTo("access-new");
        assertThat(stored[0].refreshToken()).isEqualTo("refresh-new");
        verify(httpSession, never()).invalidate();
    }

    @Test
    void successfulRefreshOfAReplacedSessionIsDiscardedAndLeavesTheNewLoginUntouched() {
        // A new login replaces the session record while the IdP call of the
        // old one still runs. The successful refresh result belongs to the
        // old session: it must be discarded, and the new login must stay
        // untouched - no token overwrite, no clock reset, no invalidation.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        Instant now = START.plusSeconds(1800);
        // Every field of the replacement differs from what a wrongly applied
        // refresh would write (it would write the clock instant `now`, an
        // access token issued at `now` and expiring at `now + 3600`, and the
        // rotated refresh token). Same values would make the assertions
        // below unable to fail.
        Instant replacementAccessIssuedAt = now.minusSeconds(900);
        Instant replacementAccessExpiresAt = now.plusSeconds(1200);
        Instant replacementRecordedAt = now.minusSeconds(300);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                replacementAccessIssuedAt, replacementAccessExpiresAt,
                "refresh-new", "id-new", now, replacementRecordedAt);

        List<String> presented = new ArrayList<>();
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    presented.add(token);
                    servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacement);
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        // TASK-109: a successful refresh whose record was replaced meanwhile is
        // discarded and reported as REPLACED (not ACTIVE), so the filter can
        // tell it apart from a fresh token set.
        assertThat(service.ensureFresh(servletSession)).isEqualTo(BffSessionService.State.REPLACED);
        // Asserted outside the lambda: a stub that is never called would
        // otherwise leave the test silently vacuous.
        assertThat(presented).containsExactly("refresh-1");
        assertThat(servletSession.isInvalid())
                .as("a discarded refresh must not invalidate the session")
                .isFalse();
        assertThat(service.load(servletSession)).isSameAs(replacement);
        assertThat(replacement.accessToken()).isEqualTo("access-new");
        assertThat(replacement.refreshToken()).isEqualTo("refresh-new");
        assertThat(replacement.accessTokenIssuedAt()).isEqualTo(replacementAccessIssuedAt);
        assertThat(replacement.accessTokenExpiresAt()).isEqualTo(replacementAccessExpiresAt);
        assertThat(replacement.refreshTokenIssuedAt()).isEqualTo(replacementRecordedAt);
        assertThat(replacement.lastAccessAt()).isEqualTo(replacementRecordedAt);
    }

    @Test
    void refreshResultIsDiscardedWhenTheSubjectChangedButTheRefreshTokenDidNot() {
        // isSameSession requires both the subject and the refresh credential to
        // match. A record with another subject but the very same refresh token
        // is a different session: checking only the refresh token would wrongly
        // apply the old refresh result to it.
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now.minusSeconds(900), now.plusSeconds(1200), "refresh-1", "id-new",
                now, now.minusSeconds(300));

        List<String> presented = new ArrayList<>();
        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    presented.add(token);
                    stored[0] = replacement;
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        // TASK-109: isSameSession requires subject and refresh credential to
        // match; a changed subject makes this a REPLACED session, not ACTIVE.
        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.REPLACED);
        assertThat(presented).containsExactly("refresh-1");
        assertThat(stored[0]).isSameAs(replacement);
        assertThat(stored[0].accessToken()).isEqualTo("access-new");
        assertThat(stored[0].refreshToken()).isEqualTo("refresh-1");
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
    void transientIoErrorOnRefreshKeepsTheSession() {
        BffSession stored = sessionKeptAcrossRefresh(token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    new ResourceAccessException("I/O error on POST request",
                            new IOException("Connection reset by peer")));
        });

        assertThat(refreshService.ensureFresh(httpSession))
                .isEqualTo(BffSessionService.State.ACTIVE);
        verify(httpSession, never()).invalidate();
        assertStaleTokensWereNotBookedAsFresh(stored);
    }

    @Test
    void transientIdpServerErrorOnRefreshKeepsTheSession() {
        BffSession stored = sessionKeptAcrossRefresh(token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    HttpServerErrorException.create(
                            HttpStatus.SERVICE_UNAVAILABLE, "503 Service Unavailable",
                            HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));
        });

        assertThat(refreshService.ensureFresh(httpSession))
                .isEqualTo(BffSessionService.State.ACTIVE);
        verify(httpSession, never()).invalidate();
        assertStaleTokensWereNotBookedAsFresh(stored);
    }

    @Test
    void oauth2ErrorOtherThanInvalidGrantKeepsTheSession() {
        BffSession stored = sessionKeptAcrossRefresh(token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    new OAuth2AuthenticationException(
                            new OAuth2Error("temporarily_unavailable")));
        });

        assertThat(refreshService.ensureFresh(httpSession))
                .isEqualTo(BffSessionService.State.ACTIVE);
        verify(httpSession, never()).invalidate();
        assertStaleTokensWereNotBookedAsFresh(stored);
    }

    @Test
    void invalidGrantOnRefreshDestroysTheSession() {
        // The IdP refuses the grant: the refresh token is dead and only a new
        // sign-in helps. Modelled as the real client reports it - a
        // RefreshFailedException around the 400 response of the token endpoint.
        BffSessionService service = service(START.plusSeconds(1800), token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    HttpClientErrorException.create(
                            HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                            "{\"error\":\"invalid_grant\",\"error_description\":\"Token is not active\"}"
                                    .getBytes(StandardCharsets.UTF_8),
                            StandardCharsets.UTF_8));
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
    }

    @Test
    void unauthorizedInvalidGrantBodyDestroysTheSession() {
        // The token endpoint may answer 401 as well; the body carries the code.
        BffSessionService service = service(START.plusSeconds(1800), token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    HttpClientErrorException.create(
                            HttpStatus.UNAUTHORIZED, "401 Unauthorized", HttpHeaders.EMPTY,
                            "{\"error\":\"invalid_grant\"}".getBytes(StandardCharsets.UTF_8),
                            StandardCharsets.UTF_8));
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
    }

    @Test
    void oauth2InvalidGrantDestroysTheSession() {
        BffSessionService service = service(START.plusSeconds(1800), token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    new OAuth2AuthenticationException(new OAuth2Error("invalid_grant")));
        });

        assertThat(service.ensureFresh(httpSession)).isEqualTo(BffSessionService.State.DESTROYED);
        verify(httpSession).invalidate();
    }

    @Test
    void invalidGrantOfAReplacedSessionKeepsTheNewLogin() {
        // A refresh of user A hangs at the IdP while user B signs in in the
        // same browser and replaces the session record. When the IdP then
        // refuses A's grant, only the session that started the refresh may
        // be destroyed: the fresh login of B must survive.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    // The parallel login installs the new session while the
                    // IdP call of the old one is still running.
                    servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacement);
                    throw new RefreshFailedException("Refresh token grant refused",
                            HttpClientErrorException.create(
                                    HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                                    "{\"error\":\"invalid_grant\"}"
                                            .getBytes(StandardCharsets.UTF_8),
                                    StandardCharsets.UTF_8));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(servletSession)).isEqualTo(BffSessionService.State.REPLACED);
        assertThat(servletSession.isInvalid())
                .as("the new login must not be invalidated by the failed refresh of the old one")
                .isFalse();
        assertThat(service.load(servletSession)).isSameAs(replacement);
    }

    @Test
    void invalidGrantAfterTheSessionRecordWasRemovedDoesNotInvalidateTheSession() {
        // A parallel login or logout removes the record while the refresh of
        // the old session hangs at the IdP. When its grant is then refused,
        // no record of this refresh is left: the HttpSession may already
        // carry the parallel login, so it must not be invalidated. Today the
        // catch destroys it.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        Instant now = START.plusSeconds(1800);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    servletSession.removeAttribute(BffSessionService.SESSION_ATTRIBUTE);
                    throw new RefreshFailedException("Refresh token grant refused",
                            HttpClientErrorException.create(
                                    HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                                    "{\"error\":\"invalid_grant\"}"
                                            .getBytes(StandardCharsets.UTF_8),
                                    StandardCharsets.UTF_8));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(servletSession))
                .as("a refresh whose record is already gone reports the session as absent")
                .isEqualTo(BffSessionService.State.ABSENT);
        assertThat(servletSession.isInvalid())
                .as("a removed record must not lead to invalidating a possibly replaced session")
                .isFalse();
    }

    @Test
    void invalidGrantOfAReplacedSessionReturnsReplacedState() {
        // A refresh of user A hangs at the IdP while user B signs in in the
        // same browser and replaces the session record. When the IdP then
        // refuses A's grant, the session is REPLACED: the filter must reject
        // the request with 401 but not invalidate the session (the new login
        // must survive).
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    // The parallel login installs the new session while the
                    // IdP call of the old one is still running.
                    servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacement);
                    throw new RefreshFailedException("Refresh token grant refused",
                            HttpClientErrorException.create(
                                    HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                                    "{\"error\":\"invalid_grant\"}"
                                            .getBytes(StandardCharsets.UTF_8),
                                    StandardCharsets.UTF_8));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(servletSession))
                .as("a refresh whose session was replaced must report REPLACED")
                .isEqualTo(BffSessionService.State.REPLACED);
        assertThat(servletSession.isInvalid())
                .as("the new login must not be invalidated by the failed refresh of the old one")
                .isFalse();
        assertThat(service.load(servletSession)).isSameAs(replacement);
    }

    @Test
    void successfulRefreshOfAReplacedSessionReturnsReplacedState() {
        // A new login replaces the session record while the IdP call of the
        // old one still runs. The successful refresh result belongs to the
        // old session: it must be discarded, and the new login must stay
        // untouched. The state must be REPLACED so the filter can distinguish
        // it from ACTIVE (fresh tokens) and DESTROYED (invalidated).
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-2", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    assertThat(token).isEqualTo("refresh-1");
                    servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacement);
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(servletSession))
                .as("a successful refresh whose session was replaced must report REPLACED")
                .isEqualTo(BffSessionService.State.REPLACED);
        assertThat(servletSession.isInvalid())
                .as("a discarded refresh must not invalidate the session")
                .isFalse();
        assertThat(service.load(servletSession)).isSameAs(replacement);
        assertThat(replacement.accessToken()).isEqualTo("access-new");
        assertThat(replacement.refreshToken()).isEqualTo("refresh-new");
        assertThat(replacement.refreshTokenIssuedAt()).isEqualTo(now);
        assertThat(replacement.lastAccessAt()).isEqualTo(now);
    }

    @Test
    void successfulRefreshOfSameUserReplacedSessionReturnsReplacedState() {
        // A re-login of the same user keeps the subject but installs a new
        // refresh token. The old refresh result must still be discarded with
        // REPLACED state: the subject alone does not identify the session.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        Instant now = START.plusSeconds(1800);
        BffSession replacement = new BffSession(
                "user-1", List.of("ROLE_USER"), "access-new",
                now, now.plusSeconds(3600), "refresh-new", "id-new", now, now);

        BffSessionService service = new BffSessionService(
                policy,
                token -> {
                    assertThat(token).isEqualTo("refresh-1");
                    servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, replacement);
                    return new TokenResponse(accessTokenWithRoles("user"), "refresh-2", null,
                            now, now.plusSeconds(3600));
                },
                Clock.fixed(now, ZoneOffset.UTC));

        assertThat(service.ensureFresh(servletSession))
                .as("a refresh replaced by same-user re-login must report REPLACED")
                .isEqualTo(BffSessionService.State.REPLACED);
        assertThat(servletSession.isInvalid())
                .as("the new login must not be invalidated")
                .isFalse();
        assertThat(service.load(servletSession)).isSameAs(replacement);
        assertThat(replacement.accessToken()).isEqualTo("access-new");
        assertThat(replacement.refreshToken()).isEqualTo("refresh-new");
    }

    @Test
    void badRequestWithAnEmptyBodyKeepsTheSession() {
        BffSession stored = sessionKeptAcrossRefresh(token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    HttpClientErrorException.create(
                            HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                            new byte[0], StandardCharsets.UTF_8));
        });

        assertThat(refreshService.ensureFresh(httpSession))
                .isEqualTo(BffSessionService.State.ACTIVE);
        verify(httpSession, never()).invalidate();
        assertStaleTokensWereNotBookedAsFresh(stored);
    }

    @Test
    void badRequestWithANonJsonBodyKeepsTheSession() {
        BffSession stored = sessionKeptAcrossRefresh(token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    HttpClientErrorException.create(
                            HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                            "<html><body>Bad Request</body></html>"
                                    .getBytes(StandardCharsets.UTF_8),
                            StandardCharsets.UTF_8));
        });

        assertThat(refreshService.ensureFresh(httpSession))
                .isEqualTo(BffSessionService.State.ACTIVE);
        verify(httpSession, never()).invalidate();
        assertStaleTokensWereNotBookedAsFresh(stored);
    }

    @Test
    void temporarilyUnavailableWithInvalidGrantInTheDescriptionKeepsTheSession() {
        // Only the error code decides. The substring in the description is
        // prose and must not destroy the session.
        BffSession stored = sessionKeptAcrossRefresh(token -> {
            throw new RefreshFailedException("Refresh token grant refused",
                    HttpClientErrorException.create(
                            HttpStatus.BAD_REQUEST, "400 Bad Request", HttpHeaders.EMPTY,
                            ("{\"error\":\"temporarily_unavailable\","
                                    + "\"error_description\":\"upstream said invalid_grant\"}")
                                    .getBytes(StandardCharsets.UTF_8),
                            StandardCharsets.UTF_8));
        });

        assertThat(refreshService.ensureFresh(httpSession))
                .isEqualTo(BffSessionService.State.ACTIVE);
        verify(httpSession, never()).invalidate();
        assertStaleTokensWereNotBookedAsFresh(stored);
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

    @Test
    void loadOfAnAlreadyInvalidatedSessionReturnsNull() {
        // A concurrent logout or the container can invalidate the session
        // between lookup and read. A real session object rejects the read with
        // IllegalStateException; load must report it as gone instead.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        servletSession.invalidate();
        BffSessionService service = new BffSessionService(
                policy, token -> {
                    throw new AssertionError("must not refresh");
                }, Clock.fixed(START, ZoneOffset.UTC));

        assertThat(service.load(servletSession)).isNull();
    }

    @Test
    void ensureFreshOfAnInvalidatedSessionIsNotReportedAsAbsent() {
        // load() reports an invalidated session as null, exactly like a valid
        // session without a BFF record. The filter must tell the two apart
        // (invalidated ends the request, absent continues), so ensureFresh has
        // to make the difference under the session lock instead of answering
        // with a plain ABSENT.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        servletSession.invalidate();
        BffSessionService service = new BffSessionService(
                policy, token -> {
                    throw new AssertionError("must not refresh");
                }, Clock.fixed(START, ZoneOffset.UTC));

        assertThat(servletSession.isInvalid()).isTrue();
        assertThat(service.load(servletSession)).isNull();
        assertThat(service.ensureFresh(servletSession))
                .as("an invalidated session must be reported as DESTROYED, not as absent")
                .isEqualTo(BffSessionService.State.DESTROYED);
    }

    @Test
    void endSessionOfAnAlreadyInvalidatedSessionDoesNotFail() {
        // Logout must not answer 500 just because another request or the
        // container ended the session first; there is no logout hint left.
        MockHttpSession servletSession = new MockHttpSession();
        servletSession.setAttribute(BffSessionService.SESSION_ATTRIBUTE, session(START));
        servletSession.invalidate();
        BffSessionService service = new BffSessionService(
                policy, token -> {
                    throw new AssertionError("must not refresh");
                }, Clock.fixed(START, ZoneOffset.UTC));

        assertThat(service.endSession(servletSession)).isNull();
    }

    /**
     * Prepares a session whose access token is due for a proactive refresh and
     * returns the stored record. The service that acts on it is kept in
     * {@link #refreshService}.
     */
    private BffSession sessionKeptAcrossRefresh(TokenRefreshClient client) {
        BffSession[] stored = new BffSession[1];
        when(httpSession.getAttribute(BffSessionService.SESSION_ATTRIBUTE))
                .thenAnswer(invocation -> stored[0]);
        stored[0] = session(START);
        Instant now = START.plusSeconds(1800);
        refreshService = new BffSessionService(policy, client, Clock.fixed(now, ZoneOffset.UTC));
        return stored[0];
    }

    /** A failed refresh must leave the old tokens in place, not book them as fresh. */
    private static void assertStaleTokensWereNotBookedAsFresh(BffSession stored) {
        assertThat(stored.accessToken()).isEqualTo("access-1");
        assertThat(stored.refreshToken()).isEqualTo("refresh-1");
        assertThat(stored.accessTokenIssuedAt()).isEqualTo(START);
        assertThat(stored.refreshTokenIssuedAt()).isEqualTo(START);
        assertThat(stored.lastAccessAt()).isEqualTo(START);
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
