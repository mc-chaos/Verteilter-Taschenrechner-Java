package m4;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** API token negatives and the read/history rules against the running app. */
final class ApiChecks {

    private static final ObjectMapper JSON = new ObjectMapper();

    private ApiChecks() {
    }

    static void run(Checks c, AppHarness app, TestJwt jwt) throws Exception {
        Http http = new Http(app.baseUrl());
        String user1 = jwt.valid("user1-sub", List.of("user"));
        String user2 = jwt.valid("user2-sub", List.of("user"));
        String admin = jwt.valid("admin-sub", List.of("admin"));

        // --- token negatives (API-4, API-5, VC-13, VC-1 counter-check) ---
        c.equal("API-6", "no token is rejected", 401, http.get("/api/history", null).status());
        c.equal("API-1", "valid user token reads the history", 200,
                http.get("/api/history", user1).status());
        c.equal("API-4", "token without sub is rejected on a user read path", 401,
                http.get("/api/history", jwt.withoutSub()).status());
        c.equal("API-5", "id_token used as bearer is rejected", 401,
                http.get("/api/history", jwt.idToken()).status());
        c.equal("VC-13", "wrong issuer is rejected", 401,
                http.get("/api/history", jwt.wrongIssuer()).status());
        c.equal("VC-1-CC", "expired token is rejected (counter-check to silent refresh)", 401,
                http.get("/api/history", jwt.expired()).status());
        c.equal("SIG-CC", "token with a foreign signature is rejected", 401,
                http.get("/api/history", jwt.foreignSignature()).status());
        // Paired counter-check: the same path accepts the valid token, so the
        // 401s above are not a blanket rejection.
        c.check("TOKEN-CC", "the same read path accepts a valid token",
                http.get("/api/history", admin).status() == 200, "admin token");

        try (Connection db = app.connection()) {
            seedHistory(db);
            historyChecks(c, http, user1, user2, admin);
            seedReadRows(db);
            readChecks(c, http, db, user1, user2, admin);
        }
    }

    // --- seeding -----------------------------------------------------------

    private static void seedHistory(Connection db) throws Exception {
        for (String owner : List.of("user1-sub", "user2-sub", "admin-sub")) {
            for (int i = 1; i <= 12; i++) {
                insert(db, owner, "done", owner + "-h" + i, "3", null, -1000 - i);
            }
        }
    }

    private static void seedReadRows(Connection db) throws Exception {
        insert(db, "user1-sub", "done", "read-done", "7", null, -5);
        insert(db, "user1-sub", "error", "read-error", null, "CALC_ERROR", -5);
        insert(db, "user1-sub", "timeout", "read-timeout-grace", null, "TIMEOUT", -10);
        insert(db, "user1-sub", "timeout", "read-timeout-old", null, "TIMEOUT", -120);
        insert(db, "user1-sub", "pending", "read-pending", null, null, -1);
        insert(db, "user1-sub", "pending", "read-pending-timeout", null, null, -1);
    }

    private static void insert(Connection db, String owner, String status, String correlationId,
                               String result, String errorCode, long resolvedOffsetSeconds)
            throws Exception {
        try (PreparedStatement statement = db.prepareStatement(
                "INSERT INTO calculation (a, b, operator, result, owner, status, correlation_id,"
                        + " error_code, resolved_at) VALUES ('1', '2', '+', ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, result);
            statement.setString(2, owner);
            statement.setString(3, status);
            statement.setString(4, correlationId);
            statement.setString(5, errorCode);
            statement.setTimestamp(6, Timestamp.from(
                    Instant.now().plusSeconds(resolvedOffsetSeconds)));
            statement.executeUpdate();
        }
    }

    // --- history -----------------------------------------------------------

    private static void historyChecks(Checks c, Http http, String user1, String user2,
                                      String admin) throws Exception {
        JsonNode own = JSON.readTree(http.get("/api/history", user1).body());
        c.equal("HIST-1", "user1 sees exactly the newest 10", 10, own.size());
        c.check("HIST-1b", "user1 sees only own rows", everyOwner(own, "user1-sub"), owners(own));
        c.check("HIST-1c", "user1 rows are newest first", descending(own), ids(own).toString());

        JsonNode other = JSON.readTree(http.get("/api/history", user2).body());
        c.check("HIST-1d", "user2 does not see user1 rows", everyOwner(other, "user2-sub"),
                owners(other));

        JsonNode union = JSON.readTree(http.get("/api/history", admin).body());
        c.equal("HIST-2", "admin sees the union without an outer limit", 30, union.size());
        Map<String, Integer> perOwner = countOwners(union);
        c.check("HIST-2b", "admin sees at most 10 per owner",
                perOwner.values().stream().allMatch(n -> n <= 10), perOwner.toString());
        c.equal("HIST-2c", "the union covers all three owners", 3, perOwner.size());
        c.check("HIST-2d", "the union is newest first overall", descending(union), ids(union).toString());

        JsonNode first = own.get(0);
        c.check("HIST-3", "history rows carry status, correlationId and owner",
                first.has("status") && first.has("correlationId") && first.has("owner"),
                first.toString());
    }

    // --- read rule ---------------------------------------------------------

    private static void readChecks(Checks c, Http http, Connection db, String user1,
                                   String user2, String admin) throws Exception {
        Http.Response unknown = http.get("/api/results/no-such-id", user2);

        // READ-1: foreign done entry -> uniform 404, identical to unknown.
        Http.Response foreignDone = http.get("/api/results/read-done", user2);
        c.equal("READ-1", "foreign done entry is the uniform 404", 404, foreignDone.status());
        c.equal("READ-1b", "the 404 body is identical to the unknown id", unknown.body(),
                foreignDone.body());
        c.equal("READ-1-CC", "the owner reads the same entry", 200,
                http.get("/api/results/read-done", user1).status());

        // READ-2: admin opens foreign done and error.
        c.equal("READ-2", "admin opens a foreign done entry", 200,
                http.get("/api/results/read-done", admin).status());
        Http.Response error = http.get("/api/results/read-error", admin);
        JsonNode errorBody = JSON.readTree(error.body());
        c.equal("READ-2b", "admin opens a foreign error entry", 200, error.status());
        c.check("READ-2c", "error entry has a null result and the generic code",
                errorBody.get("result").isNull()
                        && "CALC_ERROR".equals(errorBody.get("errorCode").asText()),
                error.body());
        c.check("READ-2d", "error body carries no exception text, stack trace or path",
                !error.body().contains("Exception") && !error.body().contains("at io.github")
                        && !error.body().contains("/home/") && !error.body().contains("java."),
                error.body());
        c.equal("READ-2-CC", "a regular user gets the uniform 404 for the same error entry",
                404, http.get("/api/results/read-error", user2).status());

        // READ-3: admin opens a foreign timeout entry -> 404, history still shows it.
        c.equal("READ-3", "admin gets the uniform 404 for a foreign timeout entry", 404,
                http.get("/api/results/read-timeout-grace", admin).status());
        JsonNode adminHistory = JSON.readTree(http.get("/api/history", admin).body());
        c.check("READ-3b", "admin still sees the timeout entry in the history",
                containsCorrelation(adminHistory, "read-timeout-grace"), "read-timeout-grace");
        JsonNode ownerTimeout = JSON.readTree(http.get("/api/results/read-timeout-grace", user1).body());
        c.equal("READ-3-CC", "the owner opens the timeout entry", "timeout",
                ownerTimeout.get("status").asText());

        // VC-H6 / READ-TIMEOUT-GRACE: 60 s grace.
        c.equal("VC-H6", "owner reads the timeout row inside the grace window", 200,
                http.get("/api/results/read-timeout-grace", user1).status());
        c.equal("VC-H6b", "owner gets 404 for the timeout row after the grace window", 404,
                http.get("/api/results/read-timeout-old", user1).status());
        c.equal("VC-H6c", "admin gets 404 for a timeout row inside the grace window", 404,
                http.get("/api/results/read-timeout-grace", admin).status());

        // READ-4: admin repeated-reads a foreign pending entry.
        c.equal("READ-4", "admin gets the uniform 404 for a foreign pending entry", 404,
                http.get("/api/results/read-pending", admin).status());
        updateStatus(db, "read-pending", "done");
        c.equal("READ-4b", "after resolution to done the admin read succeeds", 200,
                http.get("/api/results/read-pending", admin).status());
        c.equal("READ-4c", "a foreign pending entry stays 404", 404,
                http.get("/api/results/read-pending-timeout", admin).status());
        updateStatus(db, "read-pending-timeout", "timeout");
        c.equal("READ-4d", "after resolution to timeout it stays 404 (timeout wins)", 404,
                http.get("/api/results/read-pending-timeout", admin).status());

        // READ-PENDING-REG: regular user reads a foreign pending entry.
        insert(db, "user1-sub", "pending", "read-pending-reg", null, null, -1);
        c.equal("READ-PENDING-REG", "regular user gets the uniform 404 for a foreign pending entry",
                404, http.get("/api/results/read-pending-reg", user2).status());
    }

    private static void updateStatus(Connection db, String correlationId, String status)
            throws Exception {
        try (PreparedStatement statement = db.prepareStatement(
                "UPDATE calculation SET status = ? WHERE correlation_id = ?")) {
            statement.setString(1, status);
            statement.setString(2, correlationId);
            statement.executeUpdate();
        }
    }

    // --- JSON helpers ------------------------------------------------------

    private static List<String> ids(JsonNode rows) {
        List<String> ids = new ArrayList<>();
        rows.forEach(row -> ids.add(row.get("id").asText()));
        return ids;
    }

    private static boolean descending(JsonNode rows) {
        long previous = Long.MAX_VALUE;
        for (JsonNode row : rows) {
            long id = row.get("id").asLong();
            if (id > previous) {
                return false;
            }
            previous = id;
        }
        return true;
    }

    private static boolean everyOwner(JsonNode rows, String owner) {
        for (JsonNode row : rows) {
            if (!owner.equals(row.get("owner").asText())) {
                return false;
            }
        }
        return true;
    }

    private static String owners(JsonNode rows) {
        List<String> owners = new ArrayList<>();
        rows.forEach(row -> owners.add(row.get("owner").asText()));
        return owners.stream().distinct().toList().toString();
    }

    private static Map<String, Integer> countOwners(JsonNode rows) {
        Map<String, Integer> counts = new HashMap<>();
        rows.forEach(row -> counts.merge(row.get("owner").asText(), 1, Integer::sum));
        return counts;
    }

    private static boolean containsCorrelation(JsonNode rows, String correlationId) {
        for (JsonNode row : rows) {
            if (correlationId.equals(row.get("correlationId").asText())) {
                return true;
            }
        }
        return false;
    }
}
