package m4;

import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import io.github.mcchaos.distributedcalculator.frontend.pending.TimeoutWriter;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * PARALLEL-ISO-1, the both-order timeout proof (VC-H3), READ-TIMEOUT-GRACE and
 * the atomic predicate under transition (VC-H4).
 *
 * <p>PARALLEL-ISO-1 runs three authenticated principals (user1, user2, admin)
 * released together behind a barrier. It proves owner-only delivery, correct
 * owner attribution and the uniform 404 for foreign reads at the frontend
 * interface. The SOAP and JMS transport are not in the loop: without the
 * compose stack the harness cannot interleave real SOAP sends and JMS replies.
 * That limitation is stated in tests/m4/README.md and in the task evidence;
 * the full-stack run remains required for story 34.8 acceptance.</p>
 */
final class ParallelTimeoutChecks {

    private ParallelTimeoutChecks() {
    }

    static void run(Checks c, AppHarness app, TestJwt jwt) throws Exception {
        Http http = new Http(app.baseUrl());
        String user1 = jwt.valid("user1-sub", List.of("user"));
        String user2 = jwt.valid("user2-sub", List.of("user"));
        String admin = jwt.valid("admin-sub", List.of("admin"));

        bothOrderTimeout(c, app, http, user1, user2, admin);
        timeoutGrace(c, app, http, user1, user2, admin);
        atomicPredicateUnderTransition(c, app, http, user1, user2, admin);
        parallelIsolation(c, app, http, user1, user2, admin);
    }

    // --- VC-H3: both orders ------------------------------------------------

    private static void bothOrderTimeout(Checks c, AppHarness app, Http http,
                                         String user1, String user2, String admin) throws Exception {
        JdbcTemplate jdbc = app.context().getBean(JdbcTemplate.class);
        TimeoutWriter writer = app.context().getBean(TimeoutWriter.class);
        jdbc.execute("ALTER TABLE calculation ADD CONSTRAINT ux_m4_correlation UNIQUE (correlation_id)");

        // Order one: the timeout insert lands first, the late backend done row
        // is discarded by the unique constraint.
        String orderOne = "bo-timeout-first";
        writer.record(orderOne, "user1-sub", "6", "7", "*", Instant.now());
        boolean lateInsertRejected = false;
        try {
            insertDone(jdbc, orderOne, "user1-sub", "42");
        } catch (DataIntegrityViolationException duplicate) {
            lateInsertRejected = true;
        }
        Map<String, Object> first = row(jdbc, orderOne);
        c.check("VC-H3-1a", "order one: the late backend insert is discarded",
                lateInsertRejected, "rejected=" + lateInsertRejected);
        c.equal("VC-H3-1b", "order one: exactly one stored row", 1L, count(jdbc, orderOne));
        c.equal("VC-H3-1c", "order one: the row stays timeout", "timeout", first.get("STATUS"));
        c.equal("VC-H3-1d", "order one: the submitter is the owner", "user1-sub", first.get("OWNER"));

        // Order two: the backend done row lands first, the frontend expiry
        // transaction supersedes that single row to timeout.
        String orderTwo = "bo-done-first";
        insertDone(jdbc, orderTwo, "user1-sub", "42");
        writer.record(orderTwo, "user1-sub", "6", "7", "*", Instant.now());
        Map<String, Object> second = row(jdbc, orderTwo);
        c.equal("VC-H3-2a", "order two: exactly one stored row", 1L, count(jdbc, orderTwo));
        c.equal("VC-H3-2b", "order two: the done row is superseded to timeout",
                "timeout", second.get("STATUS"));
        c.check("VC-H3-2c", "order two: the result is cleared",
                second.get("RESULT") == null, String.valueOf(second.get("RESULT")));
        c.equal("VC-H3-2d", "order two: the error code is TIMEOUT", "TIMEOUT", second.get("ERROR_CODE"));
        c.equal("VC-H3-2e", "order two: the owner stays the submitter", "user1-sub", second.get("OWNER"));
        c.check("VC-H3-2f", "order two: resolved_at is set",
                second.get("RESOLVED_AT") != null, String.valueOf(second.get("RESOLVED_AT")));

        // Owner guard: an expiry for a foreign principal must not supersede.
        String foreignOwner = "bo-owner-guard";
        insertDone(jdbc, foreignOwner, "user1-sub", "42");
        writer.record(foreignOwner, "user2-sub", "6", "7", "*", Instant.now());
        Map<String, Object> guarded = row(jdbc, foreignOwner);
        c.equal("VC-H3-3a", "a foreign owner cannot supersede the row", "done", guarded.get("STATUS"));
        c.equal("VC-H3-3b", "the row keeps its owner", "user1-sub", guarded.get("OWNER"));

        // Both orders are readable by the owner and nobody else.
        c.equal("VC-H3-4a", "the owner reads the order-one timeout", "timeout",
                jsonStatus(http.get("/api/results/" + orderOne, user1).body()));
        c.equal("VC-H3-4b", "a foreign user gets 404 for the order-one row", 404,
                http.get("/api/results/" + orderOne, user2).status());
        c.equal("VC-H3-4c", "admin gets 404 for the order-one row", 404,
                http.get("/api/results/" + orderOne, admin).status());
    }

    // --- READ-TIMEOUT-GRACE ------------------------------------------------

    private static void timeoutGrace(Checks c, AppHarness app, Http http,
                                     String user1, String user2, String admin) throws Exception {
        JdbcTemplate jdbc = app.context().getBean(JdbcTemplate.class);
        insertTimeout(jdbc, "grace-inside", "user1-sub", Instant.now().minusSeconds(10));
        insertTimeout(jdbc, "grace-outside", "user1-sub", Instant.now().minusSeconds(120));

        c.equal("READ-TIMEOUT-GRACE-1", "the owner reads the stored timeout inside 60 s", 200,
                http.get("/api/results/grace-inside", user1).status());
        c.equal("READ-TIMEOUT-GRACE-2", "the owner gets 404 after 60 s", 404,
                http.get("/api/results/grace-outside", user1).status());
        c.equal("READ-TIMEOUT-GRACE-3", "admin gets 404 inside the grace window", 404,
                http.get("/api/results/grace-inside", admin).status());
        c.equal("READ-TIMEOUT-GRACE-4", "a foreign user gets 404 inside the grace window", 404,
                http.get("/api/results/grace-inside", user2).status());
        c.equal("READ-TIMEOUT-GRACE-5", "the expired row remains for listing and retention",
                1L, count(jdbc, "grace-outside"));
    }

    // --- VC-H4: atomic predicate under transition --------------------------

    private static void atomicPredicateUnderTransition(Checks c, AppHarness app, Http http,
                                                       String user1, String user2, String admin)
            throws Exception {
        JdbcTemplate jdbc = app.context().getBean(JdbcTemplate.class);
        String correlation = "vc-h4-transition";
        insertPending(jdbc, correlation, "user1-sub");

        ConcurrentLinkedQueue<String> violations = new ConcurrentLinkedQueue<>();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            Future<?> owner = pool.submit(() -> readLoop(http, correlation, user1, true, violations));
            Future<?> foreignUser = pool.submit(() -> readLoop(http, correlation, user2, false, violations));
            Future<?> foreignAdmin = pool.submit(() -> readLoop(http, correlation, admin, false, violations));
            Future<?> transition = pool.submit(() -> {
                sleep(150);
                jdbc.update("UPDATE calculation SET status = 'timeout', error_code = 'TIMEOUT',"
                        + " resolved_at = ? WHERE correlation_id = ?", Timestamp.from(Instant.now()),
                        correlation);
            });
            owner.get(5, TimeUnit.SECONDS);
            foreignUser.get(5, TimeUnit.SECONDS);
            foreignAdmin.get(5, TimeUnit.SECONDS);
            transition.get(5, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        c.check("VC-H4", "no foreign or mixed snapshot across pending to timeout",
                violations.isEmpty(), String.join("; ", violations));
    }

    private static void readLoop(Http http, String correlation, String token, boolean owner,
                                 ConcurrentLinkedQueue<String> violations) {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(600);
        while (System.nanoTime() < end) {
            try {
                Http.Response response = http.get("/api/results/" + correlation, token);
                if (!owner) {
                    if (response.status() != 404) {
                        violations.add("foreign read got " + response.status() + " " + response.body());
                    }
                } else if (response.status() == 200) {
                    String status = jsonStatus(response.body());
                    if (!"timeout".equals(status)) {
                        violations.add("owner read a mixed snapshot: " + response.body());
                    }
                } else if (response.status() != 202) {
                    violations.add("owner read got " + response.status() + " " + response.body());
                }
            } catch (Exception error) {
                violations.add("read failed: " + error);
            }
        }
    }

    // --- PARALLEL-ISO-1 ----------------------------------------------------

    private static void parallelIsolation(Checks c, AppHarness app, Http http,
                                          String user1, String user2, String admin) throws Exception {
        PendingResults pending = app.context().getBean(PendingResults.class);
        JdbcTemplate jdbc = app.context().getBean(JdbcTemplate.class);
        String[] tokens = {user1, user2, admin};
        String[] subs = {"user1-sub", "user2-sub", "admin-sub"};
        String[] unknownBodies = new String[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            unknownBodies[i] = http.get("/api/results/no-such-id", tokens[i]).body();
        }

        int rounds = 25;
        CyclicBarrier barrier = new CyclicBarrier(3);
        ConcurrentLinkedQueue<String> violations = new ConcurrentLinkedQueue<>();
        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<?>[] futures = new Future<?>[3];
            for (int i = 0; i < 3; i++) {
                int index = i;
                futures[i] = pool.submit(() -> {
                    try {
                        barrier.await(5, TimeUnit.SECONDS);
                    } catch (Exception error) {
                        violations.add("barrier: " + error);
                        return;
                    }
                    for (int round = 0; round < rounds; round++) {
                        String sub = subs[index];
                        String correlation = "iso-" + sub + "-" + round;
                        pending.arm(correlation, sub, () -> {
                        });
                        pending.complete(correlation, "res-" + sub + "-" + round, null);
                        try {
                            Http.Response own =
                                    http.get("/api/results/" + correlation, tokens[index]);
                            if (own.status() != 200
                                    || !own.body().contains("res-" + sub + "-" + round)) {
                                violations.add(sub + " own read: " + own.status() + " " + own.body());
                            }
                            for (int other = 0; other < 3; other++) {
                                if (other == index) {
                                    continue;
                                }
                                Http.Response foreign =
                                        http.get("/api/results/" + correlation, tokens[other]);
                                if (foreign.status() != 404
                                        || !foreign.body().equals(unknownBodies[other])) {
                                    violations.add(subs[other] + " read " + sub + ": "
                                            + foreign.status() + " " + foreign.body());
                                }
                            }
                        } catch (Exception error) {
                            violations.add("http: " + error);
                        }
                    }
                    // Concurrent inserts prove the listing attribution.
                    for (int row = 0; row < 5; row++) {
                        insertDone(jdbc, "iso-row-" + subs[index] + "-" + row, subs[index], "1");
                    }
                    return;
                });
            }
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        c.check("PARALLEL-ISO-1", "no cross-delivery and uniform foreign 404 under concurrency",
                violations.isEmpty(), String.join("; ", violations));

        for (int i = 0; i < 3; i++) {
            String body = http.get("/api/history", tokens[i]).body();
            boolean ownOnly = i == 2 || !body.contains("\"owner\":\"")
                    || everyOwner(body, subs[i]);
            c.check("PARALLEL-ISO-1-h" + i, subs[i] + " listing is attributed to its owner",
                    ownOnly, body.length() > 120 ? body.substring(0, 120) : body);
        }
        String adminHistory = http.get("/api/history", admin).body();
        c.check("PARALLEL-ISO-1-union", "admin sees the union of all three owners",
                adminHistory.contains("user1-sub") && adminHistory.contains("user2-sub")
                        && adminHistory.contains("admin-sub"),
                "owners present");

        // Owner attribution of timeout entries under the same barrier.
        PendingResults shortLived = new PendingResults(Duration.ofMillis(120), Duration.ofSeconds(60));
        CyclicBarrier timeoutBarrier = new CyclicBarrier(3);
        ExecutorService timeoutPool = Executors.newFixedThreadPool(3);
        try {
            for (int i = 0; i < 3; i++) {
                String sub = subs[i];
                String correlation = "iso-timeout-" + sub;
                timeoutPool.submit(() -> {
                    try {
                        timeoutBarrier.await(5, TimeUnit.SECONDS);
                    } catch (Exception error) {
                        return;
                    }
                    shortLived.arm(correlation, sub, () -> {
                    });
                });
            }
        } finally {
            timeoutPool.shutdown();
            timeoutPool.awaitTermination(5, TimeUnit.SECONDS);
        }
        sleep(400);
        for (int i = 0; i < 3; i++) {
            PendingResults.Snapshot own =
                    shortLived.get("iso-timeout-" + subs[i], subs[i]);
            c.check("PARALLEL-ISO-1-t" + i, subs[i] + " owns its timeout entry",
                    own != null && PendingResults.TIMEOUT.equals(own.status()),
                    String.valueOf(own));
            int foreign = (i + 1) % 3;
            c.check("PARALLEL-ISO-1-tf" + i, subs[foreign] + " cannot open it",
                    shortLived.get("iso-timeout-" + subs[i], subs[foreign]) == null,
                    "foreign snapshot");
        }
    }

    // --- helpers -----------------------------------------------------------

    private static boolean everyOwner(String historyJson, String owner) {
        int index = 0;
        while ((index = historyJson.indexOf("\"owner\":\"", index)) >= 0) {
            int start = index + "\"owner\":\"".length();
            int end = historyJson.indexOf('"', start);
            if (end < 0 || !historyJson.substring(start, end).equals(owner)) {
                return false;
            }
            index = end;
        }
        return true;
    }

    private static String jsonStatus(String body) {
        int index = body.indexOf("\"status\":\"");
        if (index < 0) {
            return null;
        }
        int start = index + "\"status\":\"".length();
        return body.substring(start, body.indexOf('"', start));
    }

    private static void insertDone(JdbcTemplate jdbc, String correlation, String owner,
                                   String result) {
        jdbc.update("INSERT INTO calculation (a, b, operator, result, owner, status,"
                        + " correlation_id, resolved_at) VALUES ('1', '2', '+', ?, ?, 'done', ?, ?)",
                result, owner, correlation, Timestamp.from(Instant.now()));
    }

    private static void insertPending(JdbcTemplate jdbc, String correlation, String owner) {
        jdbc.update("INSERT INTO calculation (a, b, operator, result, owner, status,"
                        + " correlation_id, resolved_at) VALUES ('1', '2', '+', NULL, ?, 'pending', ?, ?)",
                owner, correlation, Timestamp.from(Instant.now()));
    }

    private static void insertTimeout(JdbcTemplate jdbc, String correlation, String owner,
                                      Instant resolvedAt) {
        jdbc.update("INSERT INTO calculation (a, b, operator, result, owner, status,"
                        + " correlation_id, error_code, resolved_at)"
                        + " VALUES ('1', '2', '/', NULL, ?, 'timeout', ?, 'TIMEOUT', ?)",
                owner, correlation, Timestamp.from(resolvedAt));
    }

    private static long count(JdbcTemplate jdbc, String correlation) {
        Long value = jdbc.queryForObject(
                "SELECT COUNT(*) FROM calculation WHERE correlation_id = ?", Long.class, correlation);
        return value == null ? 0 : value;
    }

    private record StoredRow(String status, String result, String errorCode, String owner,
                             Timestamp resolvedAt) {
    }

    private static Map<String, Object> row(JdbcTemplate jdbc, String correlation) {
        StoredRow stored = jdbc.queryForObject(
                "SELECT status, result, error_code, owner, resolved_at"
                        + " FROM calculation WHERE correlation_id = ?",
                (resultSet, index) -> new StoredRow(
                        resultSet.getString("status"),
                        resultSet.getString("result"),
                        resultSet.getString("error_code"),
                        resultSet.getString("owner"),
                        resultSet.getTimestamp("resolved_at")),
                correlation);
        Map<String, Object> values = new java.util.HashMap<>();
        values.put("STATUS", stored == null ? null : stored.status());
        values.put("RESULT", stored == null ? null : stored.result());
        values.put("ERROR_CODE", stored == null ? null : stored.errorCode());
        values.put("OWNER", stored == null ? null : stored.owner());
        values.put("RESOLVED_AT", stored == null ? null : stored.resolvedAt());
        return values;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
