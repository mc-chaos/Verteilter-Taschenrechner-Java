package m4;

import io.github.mcchaos.distributedcalculator.frontend.cleanup.RetentionFacade;
import io.github.mcchaos.distributedcalculator.frontend.history.HistoryRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** RET-1 to RET-5 and the TASK-48 admin lifecycle cases. */
final class RetentionChecks {

    private static final String ADMIN = "admin-sub-1";
    private static final int KEEP = 10;

    private RetentionChecks() {
    }

    static void run(Checks c) throws Exception {
        retentionBasics(c);
        task48(c);
    }

    // --- RET-1 to RET-5 ----------------------------------------------------

    private static void retentionBasics(Checks c) throws Exception {
        String url = "jdbc:h2:mem:m4ret;DB_CLOSE_DELAY=-1";
        try (Connection db = DriverManager.getConnection(url, "sa", "")) {
            createSchema(db);
            insert(db, "user1-sub", 15);
            insert(db, "user2-sub", 3);
            insert(db, ADMIN, 15);
            Path adminFile = adminFile(ADMIN, 5);

            // RET-1: dry-run prints per-owner counts and deletes nothing.
            RetentionFacade.Run dry = RetentionFacade.run(db, adminFile, 5L, false, null);
            c.equal("RET-1", "dry-run exits 0", 0, dry.exit());
            c.check("RET-1b", "dry-run prints the per-owner would-delete count",
                    dry.out().contains("owner=user1-sub stored=15 would-delete=5"),
                    dry.out().replace('\n', '|'));
            c.equal("RET-1c", "dry-run deletes nothing", 33, count(db));

            // RET-3: apply without confirmation deletes nothing.
            RetentionFacade.Run denied = RetentionFacade.run(db, adminFile, 5L, true, "n\n");
            c.equal("RET-3", "apply with answer n deletes nothing", 33, count(db));
            c.check("RET-3b", "apply with answer n reports the abort",
                    denied.out().contains("Aborted"), denied.out().replace('\n', '|'));
            RetentionFacade.Run noTty = RetentionFacade.run(db, adminFile, 5L, true, null);
            c.equal("RET-3c", "apply with no input deletes nothing", 33, count(db));

            // RET-2: apply keeps the newest 10 per non-admin owner.
            RetentionFacade.Run apply = RetentionFacade.run(db, adminFile, 5L, true, "y\n");
            c.equal("RET-2", "apply exits 0", 0, apply.exit());
            c.equal("RET-2b", "user1 is capped at 10", 10, countOwner(db, "user1-sub"));
            c.check("RET-2c", "only the oldest excess of user1 was deleted",
                    !exists(db, "user1-sub-c1") && exists(db, "user1-sub-c6"),
                    "c1 deleted, c6 kept");
            c.equal("RET-2d", "user2 keeps all 3 rows", 3, countOwner(db, "user2-sub"));
            c.equal("RET-2e", "the configured admin keeps all 15 rows", 15, countOwner(db, ADMIN));
            c.equal("RET-2f", "apply deleted exactly the 5 excess rows", 28, count(db));

            // RET-5: cleaned ids are 404 and the cleanup identity appears nowhere.
            HistoryRepository history = new HistoryRepository(jdbc(url));
            List<String> deleted = correlationIds(db, "user1-sub", 1, 5);
            boolean allGone = true;
            for (String correlation : deleted) {
                allGone &= history.findReadable(correlation, "user1-sub", false, Instant.now()).isEmpty();
            }
            c.check("RET-5", "deleted correlation ids read as the uniform 404", allGone,
                    deleted.toString());
            c.check("RET-5b", "the cleanup identity appears in no history row",
                    !history.findHistory(ADMIN, true).stream()
                            .anyMatch(row -> row.owner().toLowerCase().contains("cleanup")),
                    "owners=" + history.findHistory(ADMIN, true).stream()
                            .map(row -> row.owner()).distinct().toList());

            // Counter-check: the newest rows survive.
            Optional<HistoryRepository.StoredResult> newest =
                    history.findReadable("user1-sub-c15", "user1-sub", false, Instant.now());
            c.check("RET-2-CC", "the newest row survives the apply", newest.isPresent(), "c15");
        }

        // RET-4: fewer than 10 is a no-op and concurrent applies serialise.
        String url4 = "jdbc:h2:mem:m4ret4;DB_CLOSE_DELAY=-1";
        try (Connection db = DriverManager.getConnection(url4, "sa", "")) {
            createSchema(db);
            insert(db, "user2-sub", 3);
            Path adminFile = adminFile(ADMIN, 5);
            RetentionFacade.Run noop = RetentionFacade.run(db, adminFile, 5L, true, "y\n");
            c.equal("RET-4", "fewer than 10 rows is a no-op", 0, noop.exit());
            c.equal("RET-4b", "the no-op keeps all rows", 3, count(db));
        }
        concurrentApply(c);
    }

    private static void concurrentApply(Checks c) throws Exception {
        String url = "jdbc:h2:mem:m4ret4c;DB_CLOSE_DELAY=-1";
        try (Connection seed = DriverManager.getConnection(url, "sa", "")) {
            createSchema(seed);
            insert(seed, "user1-sub", 25);
        }
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            results.add(pool.submit(() -> {
                try (Connection db = DriverManager.getConnection(url, "sa", "")) {
                    start.await();
                    return RetentionFacade.deleteExcess(db, ADMIN);
                }
            }));
        }
        start.countDown();
        int deleted = results.get(0).get(30, TimeUnit.SECONDS)
                + results.get(1).get(30, TimeUnit.SECONDS);
        pool.shutdown();
        try (Connection db = DriverManager.getConnection(url, "sa", "")) {
            c.equal("RET-4c", "two concurrent applies leave exactly the newest 10", 10, count(db));
            c.equal("RET-4d", "the concurrent runs deleted the 15 excess rows once", 15, deleted);
        }
    }

    // --- TASK-48 ----------------------------------------------------------

    private static void task48(Checks c) throws Exception {
        String url = "jdbc:h2:mem:m4task48;DB_CLOSE_DELAY=-1";
        try (Connection db = DriverManager.getConnection(url, "sa", "")) {
            createSchema(db);
            insert(db, ADMIN, 15);
            insert(db, "second-admin-sub", 15);
            insert(db, "user1-sub", 15);

            // Missing marker aborts before the first deletion.
            Path noMarker = Files.createTempFile("m4-no-marker", ".properties");
            Files.writeString(noMarker, "retention.admin.sub=" + ADMIN + "\ngeneration=5\n",
                    StandardCharsets.UTF_8);
            RetentionFacade.Run missing = RetentionFacade.run(db, noMarker, 5L, true, "y\n");
            c.equal("T48-MARKER", "a missing marker aborts", 2, missing.exit());
            c.equal("T48-MARKERb", "a missing marker deletes nothing", 45, count(db));

            // Generation mismatch (re-created admin) aborts before deletion.
            Path stale = adminFile(ADMIN, 6);
            RetentionFacade.Run mismatch = RetentionFacade.run(db, stale, 5L, true, "y\n");
            c.equal("T48-GEN", "a generation mismatch aborts", 2, mismatch.exit());
            c.equal("T48-GENb", "a generation mismatch deletes nothing", 45, count(db));
            c.check("T48-GENc", "the abort names the re-created admin account risk",
                    mismatch.err().contains("adjust the configuration"),
                    mismatch.err().replace('\n', '|'));

            // Only the one configured sub is exempt; a second admin gets none.
            Path configured = adminFile(ADMIN, 5);
            RetentionFacade.run(db, configured, 5L, true, "y\n");
            c.equal("T48-ONLY", "the configured admin sub keeps all rows", 15, countOwner(db, ADMIN));
            c.equal("T48-SECOND", "a second admin sub is capped at 10", 10,
                    countOwner(db, "second-admin-sub"));

            // After re-creation: rows of the former admin are ordinary owners.
            insert(db, ADMIN, 15);
            insert(db, "admin-new-sub", 15);
            Path recreated = adminFile("admin-new-sub", 6);
            RetentionFacade.Run adjusted = RetentionFacade.run(db, recreated, 6L, true, "y\n");
            c.equal("T48-RECREATE", "after adjusting the config the run succeeds", 0,
                    adjusted.exit());
            c.equal("T48-FORMER", "the former admin rows are capped at 10", 10,
                    countOwner(db, ADMIN));
            c.equal("T48-NEW", "the new configured admin keeps all rows", 15,
                    countOwner(db, "admin-new-sub"));

            // The configured file is the sole exemption source (no IdP read):
            // the same rows are capped when the file names a different sub.
            insert(db, "admin-new-sub", 15);
            Path other = adminFile("someone-else", 6);
            RetentionFacade.run(db, other, 6L, true, "y\n");
            c.equal("T48-NO-IDP", "the exemption follows only the configured file", 10,
                    countOwner(db, "admin-new-sub"));
        }
    }

    // --- helpers ----------------------------------------------------------

    private static void createSchema(Connection db) throws Exception {
        try (Statement statement = db.createStatement()) {
            statement.execute("""
                    CREATE TABLE calculation (
                        id             BIGINT AUTO_INCREMENT PRIMARY KEY,
                        a              VARCHAR(255) NOT NULL,
                        b              VARCHAR(255) NOT NULL,
                        operator       VARCHAR(8)   NOT NULL,
                        result         VARCHAR(255),
                        created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        owner          VARCHAR(255) NOT NULL,
                        status         VARCHAR(255) NOT NULL,
                        correlation_id VARCHAR(255) NOT NULL,
                        error_code     VARCHAR(255),
                        resolved_at    TIMESTAMP    NOT NULL
                    )""");
        }
    }

    private static void insert(Connection db, String owner, int rows) throws Exception {
        int start = countOwner(db, owner) + 1;
        try (PreparedStatement statement = db.prepareStatement(
                "INSERT INTO calculation (a,b,operator,result,owner,status,correlation_id,resolved_at)"
                        + " VALUES ('1','2','+','3',?, 'done', ?, CURRENT_TIMESTAMP)")) {
            for (int i = start; i < start + rows; i++) {
                statement.setString(1, owner);
                statement.setString(2, owner + "-c" + i);
                statement.executeUpdate();
            }
        }
    }

    private static Path adminFile(String sub, long generation) throws Exception {
        Path file = Files.createTempFile("m4-admin", ".properties");
        Files.writeString(file, "marker=idp-bootstrap\nretention.admin.sub=" + sub
                + "\ngeneration=" + generation + "\n", StandardCharsets.UTF_8);
        return file;
    }

    private static int count(Connection db) throws Exception {
        try (Statement statement = db.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM calculation")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static int countOwner(Connection db, String owner) throws Exception {
        try (PreparedStatement statement =
                     db.prepareStatement("SELECT COUNT(*) FROM calculation WHERE owner = ?")) {
            statement.setString(1, owner);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static boolean exists(Connection db, String correlationId) throws Exception {
        try (PreparedStatement statement = db.prepareStatement(
                "SELECT COUNT(*) FROM calculation WHERE correlation_id = ?")) {
            statement.setString(1, correlationId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1) > 0;
            }
        }
    }

    private static List<String> correlationIds(Connection db, String owner, int from, int to)
            throws Exception {
        List<String> ids = new ArrayList<>();
        for (int i = from; i <= to; i++) {
            ids.add(owner + "-c" + i);
        }
        return ids;
    }

    private static JdbcTemplate jdbc(String url) {
        return new JdbcTemplate(new DriverManagerDataSource(url, "sa", ""));
    }
}
