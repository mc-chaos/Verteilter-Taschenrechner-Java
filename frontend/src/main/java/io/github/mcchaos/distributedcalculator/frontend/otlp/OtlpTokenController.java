package io.github.mcchaos.distributedcalculator.frontend.otlp;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels.ErrorResponse;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSession;
import io.github.mcchaos.distributedcalculator.frontend.session.BffSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Hands the WebUI a short-lived OTLP token for its in-memory exporter.
 *
 * <p>Only an authenticated BFF session can mint. The request is a
 * state-changing POST, so the session CSRF token applies. Excess requests get
 * HTTP 429 with a generic error and no token (S11).</p>
 */
@RestController
public class OtlpTokenController {

    private static final ErrorResponse GENERIC_ERROR =
            new ErrorResponse("OTLP_TOKEN_UNAVAILABLE", "OTLP token unavailable");

    private final BffSessionService sessions;
    private final OtlpTokenService otlpTokens;
    private final OtlpTokenHolder tokenHolder;

    public OtlpTokenController(BffSessionService sessions, OtlpTokenService otlpTokens,
                               OtlpTokenHolder tokenHolder) {
        this.sessions = sessions;
        this.otlpTokens = otlpTokens;
        this.tokenHolder = tokenHolder;
    }

    /** Response body; the WebUI reads {@code token} and {@code expires_in}. */
    public record OtlpTokenResponse(String token,
                                    @JsonProperty("expires_in") long expiresInSeconds) {
    }

    @PostMapping("/api/otlp-token")
    public ResponseEntity<?> mint(HttpServletRequest request) {
        HttpSession httpSession = request.getSession(false);
        BffSession session = sessions.load(httpSession);
        if (session == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("UNAUTHENTICATED", "Sign-in required"));
        }

        OtlpTokenService.MintResult result =
                otlpTokens.mint(httpSession.getId(), session.accessToken());
        return switch (result.outcome()) {
            case MINTED -> {
                tokenHolder.store(result.token(), result.expiresInSeconds());
                yield ResponseEntity.ok(
                        new OtlpTokenResponse(result.token(), result.expiresInSeconds()));
            }
            case RATE_LIMITED -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(GENERIC_ERROR);
            case UNAVAILABLE -> ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(GENERIC_ERROR);
        };
    }
}
