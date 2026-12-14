package io.github.mcchaos.distributedcalculator.frontend.session;

import io.github.mcchaos.distributedcalculator.frontend.config.RolesClaimConverter;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.GrantedAuthority;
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
        DESTROYED
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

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
        httpSession.setAttribute(SESSION_ATTRIBUTE, bffSession);
    }

    public BffSession load(HttpSession httpSession) {
        if (httpSession == null) {
            return null;
        }
        Object value = httpSession.getAttribute(SESSION_ATTRIBUTE);
        return value instanceof BffSession bffSession ? bffSession : null;
    }

    public State ensureFresh(HttpSession httpSession) {
        BffSession session = load(httpSession);
        if (session == null) {
            return State.ABSENT;
        }
        Instant now = clock.instant();

        if (!policy.canRefresh(session, now)) {
            httpSession.invalidate();
            return State.DESTROYED;
        }

        SessionPolicy.RefreshReason reason = policy.refreshReason(session, now);
        if (reason == SessionPolicy.RefreshReason.NONE) {
            policy.recordActivity(session, now);
            return State.ACTIVE;
        }
        if (session.refreshToken() == null || session.refreshToken().isBlank()) {
            httpSession.invalidate();
            return State.DESTROYED;
        }

        try {
            TokenResponse tokens = refreshClient.refresh(session.refreshToken());
            if (rolesChanged(session, tokens.accessToken())) {
                // The authorities in the SecurityContext still come from the
                // login, so a role change cannot be applied in place: the
                // session is dropped and the next request needs a new sign-in.
                httpSession.invalidate();
                return State.DESTROYED;
            }
            session.applyRefresh(
                    tokens.accessToken(),
                    tokens.accessTokenIssuedAt(),
                    tokens.accessTokenExpiresAt(),
                    tokens.refreshToken(),
                    tokens.idToken());
            policy.recordRefresh(session, now);
            return State.REFRESHED;
        } catch (RuntimeException error) {
            httpSession.invalidate();
            return State.DESTROYED;
        }
    }

    /**
     * Whether a refreshed access token carries a different role set than the
     * session.
     *
     * <p>An unreadable token (not a JWT) yields no role information and is
     * treated as unchanged: the token comes straight from the IdP token
     * endpoint over the server-side TLS connection, and only its claim is read
     * here to notice a change, not to authorize. Same trust argument as
     * {@code OtlpTokenInspector}.</p>
     */
    static boolean rolesChanged(BffSession session, String accessToken) {
        Optional<Set<String>> refreshed = rolesFromAccessToken(accessToken);
        return refreshed.isPresent() && !refreshed.get().equals(sessionRoles(session));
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
        BffSession session = load(httpSession);
        String idToken = session == null ? null : session.idToken();
        if (httpSession != null) {
            httpSession.invalidate();
        }
        return idToken;
    }
}
