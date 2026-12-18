package io.github.mcchaos.distributedcalculator.frontend.session;

import io.github.mcchaos.distributedcalculator.frontend.config.RolesClaimConverter;
import jakarta.servlet.http.HttpSession;
import java.lang.ref.WeakReference;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Owns the BFF session record inside the server-side {@link HttpSession}.
 *
 * <p>Every access checks the three clocks of {@link SessionPolicy}. A refresh
 * is attempted only while all bounds allow it; a refused refresh or a reached
 * bound destroys the session so protected views require a new sign-in.</p>
 */
public class BffSessionService {

    public static final String SESSION_ATTRIBUTE =
            "io.github.mcchaos.distributedcalculator.frontend.bff-session";

    /** Outcome of {@link #ensureFresh(HttpSession)}. */
    public enum State {
        ABSENT,
        ACTIVE,
        REFRESHED,
        REPLACED,
        DESTROYED
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Locks that serialize the work on one session. The identity of the
     * session object selects the lock; a fixed stripe count keeps the registry
     * bounded instead of leaking one lock per session. The id is deliberately
     * not used: {@code changeSessionId()} rotates it on the same session, and
     * the lock must stay the same for the whole session.
     */
    private static final int LOCK_STRIPES = 64;
    private static final Object[] SESSION_LOCKS = createLocks();

    /**
     * The session ended by this service on a lock stripe. A request that finds
     * its session invalidated reports it as absent when this service ended it
     * and as destroyed when the container did. One slot per stripe keeps the
     * memory bounded, and the reference is weak: the slot must not keep the
     * token-bearing session (and its access/refresh tokens) alive. A
     * collision can only turn one report into the other, and both end the
     * request.
     */
    private static final WeakReference<HttpSession>[] ENDED_SESSIONS =
            createEndedSessions();

    /**
     * Sessions with a token refresh in flight. The marker is set under the
     * session lock and removed when the IdP call returns; a second request of
     * the same session is served with the current tokens instead of waiting
     * for the IdP.
     */
    private final Set<Object> refreshesInFlight = ConcurrentHashMap.newKeySet();

    private final SessionPolicy policy;
    private final TokenRefreshClient refreshClient;
    private final Clock clock;

    public BffSessionService(SessionPolicy policy,
                             TokenRefreshClient refreshClient,
                             Clock clock) {
        this.policy = policy;
        this.refreshClient = refreshClient;
        this.clock = clock;
    }

    public void store(HttpSession httpSession, BffSession bffSession) {
        // The same lock as ensureFresh: a login must not slip between the
        // re-read and the invalidation of a refresh that lost its grant.
        synchronized (lockFor(httpSession)) {
            httpSession.setAttribute(SESSION_ATTRIBUTE, bffSession);
        }
    }

    public BffSession load(HttpSession httpSession) {
        if (httpSession == null) {
            return null;
        }
        try {
            Object value = httpSession.getAttribute(SESSION_ATTRIBUTE);
            return value instanceof BffSession bffSession ? bffSession : null;
        } catch (IllegalStateException invalidated) {
            // A concurrent logout or the container ended the session between
            // lookup and read: it is gone, not an error.
            return null;
        }
    }

    /**
     * Whether the container has already invalidated the session, so that any
     * read fails. {@link #load(HttpSession)} reports such a session as absent;
     * the filter uses this to reject the request instead of serving it.
     */
    boolean isInvalidated(HttpSession httpSession) {
        if (httpSession == null) {
            return false;
        }
        // The probe reads the session record, so it runs under the same lock
        // as store(): a parallel login must not slip between the read and the
        // decision that the session is dead. The lock is reentrant, so the
        // call from the locked section of ensureFresh is safe.
        synchronized (lockFor(httpSession)) {
            try {
                httpSession.getAttribute(SESSION_ATTRIBUTE);
                return false;
            } catch (IllegalStateException invalidated) {
                return true;
            }
        }
    }

    public State ensureFresh(HttpSession httpSession) {
        // The lock serializes the reads and writes of the session record, but
        // it is never held across the IdP call: a hanging IdP must not block a
        // second request of the same browser session.
        Object lock = lockFor(httpSession);
        Object sessionKey = sessionKey(httpSession);
        BffSession session;
        String refreshCredential;
        synchronized (lock) {
            session = load(httpSession);
            if (session == null) {
                // load() reports an invalidated session exactly like a valid
                // one without a record. The probe runs here, under the lock,
                // so a parallel login cannot store a record in between: an
                // absent record stays ABSENT, an invalidated session is
                // reported as destroyed. A session this service ended itself
                // (destroy below) is absent for the next request instead.
                if (!isInvalidated(httpSession)) {
                    return State.ABSENT;
                }
                if (wasEndedByService(httpSession)) {
                    return State.ABSENT;
                }
                return State.DESTROYED;
            }
            Instant now = clock.instant();

            // Bounds and refresh decision are re-evaluated under the lock: the
            // record may have been refreshed or destroyed while waiting.
            if (!policy.canRefresh(session, now)) {
                return destroy(httpSession);
            }

            SessionPolicy.RefreshReason reason = policy.refreshReason(session, now);
            if (reason == SessionPolicy.RefreshReason.NONE) {
                policy.recordActivity(session, now);
                return State.ACTIVE;
            }
            if (session.refreshToken() == null || session.refreshToken().isBlank()) {
                return destroy(httpSession);
            }
            if (!refreshesInFlight.add(sessionKey)) {
                // Another request of this session is already refreshing at the
                // IdP. Waiting for it would hold this request for the whole IdP
                // round trip, so it is served with the current tokens; the
                // refresh in flight applies its result under the lock.
                policy.recordActivity(session, now);
                return State.ACTIVE;
            }
            refreshCredential = session.refreshToken();
        }

        try {
            TokenResponse tokens;
            try {
                tokens = refreshClient.refresh(refreshCredential);
            } catch (RuntimeException error) {
                if (isInvalidGrant(error)) {
                    // The IdP refused the grant of the session that started
                    // the refresh. A parallel login stores its record under
                    // the session lock, so the first read runs without the
                    // lock to let that login finish. The decision then uses a
                    // second read under the lock: a record replaced in
                    // between belongs to the fresh login and must not be
                    // invalidated.
                    BffSession reRead = load(httpSession);
                    if (reRead == null) {
                        // The record is already gone (logout or the
                        // container ended the session): the HttpSession may
                        // already carry a parallel login, so it is left
                        // alone instead of being invalidated.
                        return State.ABSENT;
                    }
                    if (!isSameSession(session, reRead, refreshCredential)) {
                        return State.REPLACED;
                    }
                    synchronized (lock) {
                        BffSession current = load(httpSession);
                        if (current == null) {
                            return State.ABSENT;
                        }
                        if (!isSameSession(session, current, refreshCredential)) {
                            return State.REPLACED;
                        }
                        // Still the same session: the refresh token is dead
                        // and only a new sign-in helps.
                        return destroy(httpSession);
                    }
                }
                // A transient IdP error (I/O, 5xx, another OAuth2 error
                // code) must not end the session: the old tokens stay,
                // nothing is booked as fresh, and the next request retries.
                return State.ACTIVE;
            }

            synchronized (lock) {
                // Re-read after the IdP call: the session may have been
                // destroyed or replaced meanwhile, and only this request holds
                // the in-flight marker.
                BffSession current = load(httpSession);
                if (current == null) {
                    return State.ABSENT;
                }
                if (!isSameSession(session, current, refreshCredential)) {
                    // Another login replaced the session record while the IdP
                    // call ran: the tokens belong to the old session and are
                    // discarded. The new session stays untouched.
                    return State.REPLACED;
                }
                Instant appliedAt = clock.instant();
                if (!policy.canRefresh(current, appliedAt)) {
                    return destroy(httpSession);
                }
                if (rolesChanged(current, tokens.accessToken())) {
                    // The authorities in the SecurityContext still come from
                    // the login, so a role change cannot be applied in place:
                    // the session is dropped and the next request needs a new
                    // sign-in.
                    return destroy(httpSession);
                }
                if (!idTokenIssuerMatches(current, tokens.idToken())) {
                    // Same fail-closed rule as a refused refresh: a rotated id
                    // token from another issuer is never adopted.
                    return destroy(httpSession);
                }
                current.applyRefresh(
                        tokens.accessToken(),
                        tokens.accessTokenIssuedAt(),
                        tokens.accessTokenExpiresAt(),
                        tokens.refreshToken(),
                        tokens.idToken());
                policy.recordRefresh(current, appliedAt);
                return State.REFRESHED;
            }
        } finally {
            refreshesInFlight.remove(sessionKey);
        }
    }

    /**
     * Whether the record re-read after the IdP call still belongs to the
     * refresh that was started: same subject and same refresh credential. A
     * concurrent login replaces the session attribute with a new record.
     */
    private static boolean isSameSession(BffSession started, BffSession current,
                                         String refreshCredential) {
        return Objects.equals(started.subject(), current.subject())
                && Objects.equals(current.refreshToken(), refreshCredential);
    }

    /**
     * Identifies one browser session for the in-flight marker. The identity
     * of the session object is used, not its id: {@code changeSessionId()}
     * rotates the id on the same session, and the marker must follow the
     * session, not the id.
     */
    private static Object sessionKey(HttpSession httpSession) {
        return new SessionIdentity(httpSession);
    }

    /** Identity-based key: equal only for the same session object. */
    private record SessionIdentity(HttpSession session) {
        @Override
        public boolean equals(Object other) {
            return other instanceof SessionIdentity identity && identity.session == session;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(session);
        }
    }


    /**
     * Whether a failed refresh was refused with {@code invalid_grant}.
     *
     * <p>The refresh client wraps the HTTP error in a
     * {@link RefreshFailedException}; the OAuth2 error code is read from the
     * cause chain, either from an {@link OAuth2AuthenticationException} or
     * from the {@code error} field of a 400/401 response body of the token
     * endpoint. Anything that cannot be read as such a code is not an
     * {@code invalid_grant}.</p>
     */
    private static boolean isInvalidGrant(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof OAuth2AuthenticationException oauth2
                    && "invalid_grant".equals(oauth2.getError().getErrorCode())) {
                return true;
            }
            if (current instanceof HttpClientErrorException clientError
                    && (clientError.getStatusCode().value() == 400
                            || clientError.getStatusCode().value() == 401)
                    && oauth2ErrorCode(clientError.getResponseBodyAsString())
                            .filter("invalid_grant"::equals)
                            .isPresent()) {
                return true;
            }
            if (current.getCause() == current) {
                break;
            }
        }
        return false;
    }

    /** Reads the OAuth2 {@code error} code from a token endpoint error body. */
    private static Optional<String> oauth2ErrorCode(String body) {
        if (body == null || body.isBlank()) {
            return Optional.empty();
        }
        try {
            JsonNode payload = MAPPER.readTree(body);
            JsonNode error = payload == null ? null : payload.path("error");
            return error != null && error.isTextual() && !error.asText().isBlank()
                    ? Optional.of(error.asText())
                    : Optional.empty();
        } catch (RuntimeException parseError) {
            return Optional.empty();
        }
    }

    /** Ends the session, tolerating a concurrent or container-side invalidation. */
    private static State destroy(HttpSession httpSession) {
        try {
            httpSession.invalidate();
        } catch (IllegalStateException alreadyInvalidated) {
            // A real container rejects a second invalidation with
            // IllegalStateException: the container ended the session first, so
            // this service did not end it and must not remember it as ended.
            return State.DESTROYED;
        }
        // Remember the session for the next request, which reads the slot
        // under the same stripe lock: a session this service ended is absent,
        // not an invalidation it has to report.
        rememberEnded(httpSession);
        return State.DESTROYED;
    }

    /** Remembers that this service ended the session, without retaining it. */
    private static void rememberEnded(HttpSession httpSession) {
        ENDED_SESSIONS[stripeOf(httpSession)] = new WeakReference<>(httpSession);
    }

    /**
     * Whether this service ended the session. The marker is consumed so a
     * later request of the same session is no longer reported as absent.
     */
    private static boolean wasEndedByService(HttpSession httpSession) {
        int stripe = stripeOf(httpSession);
        WeakReference<HttpSession> ended = ENDED_SESSIONS[stripe];
        if (ended != null && ended.get() == httpSession) {
            ENDED_SESSIONS[stripe] = null;
            return true;
        }
        return false;
    }

    private static int stripeOf(HttpSession httpSession) {
        // Object identity, not the id: changeSessionId() rotates the id on
        // the same session and all requests of the session must share the
        // stripe.
        return Math.floorMod(System.identityHashCode(httpSession), SESSION_LOCKS.length);
    }

    private static Object lockFor(HttpSession httpSession) {
        return SESSION_LOCKS[stripeOf(httpSession)];
    }

    private static Object[] createLocks() {
        Object[] locks = new Object[LOCK_STRIPES];
        for (int i = 0; i < locks.length; i++) {
            locks[i] = new Object();
        }
        return locks;
    }

    @SuppressWarnings("unchecked")
    private static WeakReference<HttpSession>[] createEndedSessions() {
        return (WeakReference<HttpSession>[]) new WeakReference<?>[LOCK_STRIPES];
    }

    /**
     * Whether a refreshed id token is acceptable: absent, or carrying the same
     * issuer as the id token that established the session.
     *
     * <p>The login id token was validated against the configured issuer before
     * the session was stored ({@code SecurityConfig.requireIdTokenIssuer}), so
     * it is the trusted reference here. A refreshed id token is checked the
     * same way as at login, and an unreadable or missing reference fails
     * closed: the caller destroys the session.</p>
     */
    static boolean idTokenIssuerMatches(BffSession session, String refreshedIdToken) {
        if (refreshedIdToken == null || refreshedIdToken.isBlank()) {
            return true;
        }
        Optional<String> expected = issuerOf(session.idToken());
        Optional<String> actual = issuerOf(refreshedIdToken);
        return expected.isPresent() && actual.isPresent()
                && normalizeIssuer(expected.get()).equals(normalizeIssuer(actual.get()));
    }

    /** Reads the {@code iss} claim of a JWT-shaped token. */
    private static Optional<String> issuerOf(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return Optional.empty();
        }
        try {
            JsonNode payload = MAPPER.readTree(Base64.getUrlDecoder().decode(parts[1]));
            JsonNode issuer = payload.path("iss");
            return issuer.isTextual() && !issuer.asText().isBlank()
                    ? Optional.of(issuer.asText())
                    : Optional.empty();
        } catch (RuntimeException error) {
            return Optional.empty();
        }
    }

    /** Trims an issuer and drops trailing slashes, as the login check does. */
    private static String normalizeIssuer(String issuer) {
        String normalized = issuer.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    /**
     * Whether a refreshed access token carries a different role set than the
     * session.
     *
     * <p>An unreadable token (opaque, JWE or otherwise not a readable JWT)
     * carries no role information. Treating it as unchanged would keep stale
     * roles in the session, so it counts as a change (fail-closed): the
     * caller destroys the session and the next request needs a new sign-in.
     * A readable token is compared by its role set.</p>
     */
    static boolean rolesChanged(BffSession session, String accessToken) {
        Optional<Set<String>> refreshed = rolesFromAccessToken(accessToken);
        return refreshed.isEmpty() || !refreshed.get().equals(sessionRoles(session));
    }

    private static Set<String> sessionRoles(BffSession session) {
        return session.roles().stream()
                .filter(role -> role.startsWith("ROLE_"))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Optional<Set<String>> rolesFromAccessToken(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            return Optional.empty();
        }
        String[] parts = accessToken.split("\\.");
        if (parts.length < 2) {
            return Optional.empty();
        }
        JsonNode payload;
        try {
            payload = MAPPER.readTree(Base64.getUrlDecoder().decode(parts[1]));
        } catch (RuntimeException error) {
            return Optional.empty();
        }
        if (payload == null) {
            return Optional.empty();
        }
        List<String> raw = new ArrayList<>();
        JsonNode claim = payload.path(RolesClaimConverter.ROLES_CLAIM);
        if (claim.isArray()) {
            claim.forEach(entry -> raw.add(entry.asText()));
        } else if (claim.isTextual()) {
            raw.add(claim.asText());
        }
        return Optional.of(RolesClaimConverter.mapRoles(raw).stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toUnmodifiableSet()));
    }

    /**
     * Reads the logout hint and ends the application session.
     *
     * @return the id token for {@code id_token_hint}, or {@code null}
     */
    public String endSession(HttpSession httpSession) {
        if (httpSession == null) {
            return null;
        }
        // Same read-then-invalidate pattern as ensureFresh: the lock keeps a
        // parallel login from storing a record between read and logout.
        synchronized (lockFor(httpSession)) {
            BffSession session = load(httpSession);
            String idToken = session == null ? null : session.idToken();
            try {
                httpSession.invalidate();
            } catch (IllegalStateException alreadyInvalidated) {
                // A concurrent logout or the container ended the session
                // first: there is nothing left to end, and this service did
                // not end it, so it must not be remembered as service-ended.
                return idToken;
            }
            rememberEnded(httpSession);
            return idToken;
        }
    }
}
