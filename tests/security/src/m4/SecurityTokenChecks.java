package m4;

import java.util.List;

/**
 * API token negatives for TASK-34.7.10.3 (design checks API-2 and API-6).
 *
 * <p>Boots the frontend against an in-memory H2 database and a local test
 * issuer (same harness as the m4 suite), so an expired token signed by a
 * trusted key isolates the expiry check from the signature check, and a
 * missing token isolates the absence check. Each negative is paired with a
 * valid-token counter-check on the same path.</p>
 */
public final class SecurityTokenChecks {

    private SecurityTokenChecks() {
    }

    public static void main(String[] args) throws Exception {
        Checks checks = new Checks();
        try (TestJwt jwt = new TestJwt(); AppHarness app = new AppHarness(jwt)) {
            Http http = new Http(app.baseUrl());
            String valid = jwt.valid("user1-sub", List.of("user"));
            String expired = jwt.expired();

            // API-6: no token at all on protected paths.
            Http.Response historyWithoutAuthHeader = http.get("/api/history", null);
            checks.equal("API-6", "no token is rejected on /api/history", 401,
                    historyWithoutAuthHeader.status());
            checks.check("API-6-nodata", "no history is disclosed without a token",
                    !historyWithoutAuthHeader.body().contains("correlationId"),
                    abbreviate(historyWithoutAuthHeader.body()));
            checks.equal("API-6b", "no token is rejected on /api/results/{id}", 401,
                    http.get("/api/results/unknown-id", null).status());

            // API-2: an expired token is rejected before any endpoint logic.
            checks.equal("API-2", "expired token is rejected on /api/history", 401,
                    http.get("/api/history", expired).status());
            checks.equal("API-2b", "expired token is rejected on /api/results/{id}", 401,
                    http.get("/api/results/unknown-id", expired).status());

            // Counter-checks: the same paths are reachable with a valid token,
            // so the 401s above are not a blanket rejection.
            checks.equal("API-2-CC", "the history path accepts a valid token", 200,
                    http.get("/api/history", valid).status());
            checks.equal("API-6-CC", "the results path is reachable with a valid token", 404,
                    http.get("/api/results/unknown-id", valid).status());
        }
        System.exit(checks.report());
    }

    private static String abbreviate(String body) {
        if (body == null) {
            return "null";
        }
        return body.length() <= 120 ? body : body.substring(0, 120) + "...";
    }
}
