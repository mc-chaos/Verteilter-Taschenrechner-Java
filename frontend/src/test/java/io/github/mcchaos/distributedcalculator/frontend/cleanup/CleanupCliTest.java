package io.github.mcchaos.distributedcalculator.frontend.cleanup;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CleanupCliTest {

    private String url;
    private Connection connection;

    @BeforeEach
    void setUp() throws SQLException {
        url = "jdbc:h2:mem:cleanup-" + System.nanoTime() + ";DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000";
        connection = DriverManager.getConnection(url, "sa", "");
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE calculation (
                        id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                        a          VARCHAR(255) NOT NULL,
                        b          VARCHAR(255) NOT NULL,
                        operator   VARCHAR(8)   NOT NULL,
                        result     VARCHAR(255) NOT NULL,
                        created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )""");
        }
    }

    @AfterEach
    void tearDown() throws SQLException {
        connection.close();
    }

    @Test
    void keepsExactlyTheLastTenRows() throws SQLException {
        insertRows(15);

        int deleted = CleanupCli.deleteExcess(connection);

        assertThat(deleted).isEqualTo(5);
        assertThat(count()).isEqualTo(10);
        assertThat(ids()).containsExactly(15L, 14L, 13L, 12L, 11L, 10L, 9L, 8L, 7L, 6L);
    }

    @Test
    void dryRunChangesNothing() throws SQLException {
        insertRows(15);

        assertThat(CleanupCli.excessIds(connection)).hasSize(5);

        assertThat(count()).isEqualTo(15);
    }

    @Test
    void fewerThanTenRowsIsANoOp() throws SQLException {
        insertRows(3);

        assertThat(CleanupCli.deleteExcess(connection)).isZero();
        assertThat(count()).isEqualTo(3);
        assertThat(CleanupCli.excessIds(connection)).isEmpty();
    }

    @Test
    void keepsTheHighestIdsRegardlessOfInsertionOrder() throws SQLException {
        long[] ids = {5, 100, 7, 1, 42, 3, 88, 2, 15, 64, 9, 11};
        for (long id : ids) {
            insertRow(id);
        }

        assertThat(CleanupCli.deleteExcess(connection)).isEqualTo(2);
        assertThat(ids()).containsExactly(100L, 88L, 64L, 42L, 15L, 11L, 9L, 7L, 5L, 3L);
    }

    @Test
    void secondRunWaitsForTheFirstTransaction() throws Exception {
        insertRows(20);
        Connection first = DriverManager.getConnection(url, "sa", "");
        first.setAutoCommit(false);
        try (Statement statement = first.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id FROM calculation FOR UPDATE")) {
            while (rows.next()) {
                // Hold the row locks while the second run starts.
            }
        }

        ExecutorService pool = Executors.newSingleThreadExecutor();
        CountDownLatch started = new CountDownLatch(1);
        Future<Integer> second = pool.submit(() -> {
            started.countDown();
            try (Connection own = DriverManager.getConnection(url, "sa", "")) {
                return CleanupCli.deleteExcess(own);
            }
        });
        try {
            assertThat(started.await(5, TimeUnit.SECONDS)).isTrue();
            Thread.sleep(300);
            assertThat(second).isNotDone();

            first.commit();

            assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(10);
            assertThat(count()).isEqualTo(10);
        } finally {
            first.close();
            pool.shutdownNow();
        }
    }

    @Test
    void runDryRunPrintsTheCountAndChangesNothing() throws SQLException {
        insertRows(15);

        Result result = run(new String[] {"cleanup"}, "");

        assertThat(result.exit()).isZero();
        assertThat(result.out()).contains("Dry run: would delete 5 entries");
        assertThat(count()).isEqualTo(15);
    }

    @Test
    void runApplyDeletesAfterConfirmation() throws SQLException {
        insertRows(15);

        Result result = run(new String[] {"cleanup", "--apply"}, "y\n");

        assertThat(result.exit()).isZero();
        assertThat(result.out()).contains("Deleted 5 entries");
        assertThat(count()).isEqualTo(10);
    }

    @Test
    void runApplyAbortsWithoutConfirmation() throws SQLException {
        insertRows(15);

        Result result = run(new String[] {"cleanup", "--apply"}, "n\n");

        assertThat(result.exit()).isZero();
        assertThat(result.out()).contains("Aborted; nothing deleted.");
        assertThat(count()).isEqualTo(15);
    }

    @Test
    void runApplyWithFewerThanTenRowsIsANoOp() throws SQLException {
        insertRows(3);

        Result result = run(new String[] {"cleanup", "--apply"}, "y\n");

        assertThat(result.exit()).isZero();
        assertThat(result.out()).contains("Nothing to delete");
        assertThat(count()).isEqualTo(3);
    }

    @Test
    void runRejectsUnknownArgument() throws SQLException {
        insertRows(12);

        Result result = run(new String[] {"--force"}, "");

        assertThat(result.exit()).isEqualTo(2);
        assertThat(result.err()).contains("Unknown argument");
        assertThat(count()).isEqualTo(12);
    }

    private Result run(String[] args, String input) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = CleanupCli.run(
                args,
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8),
                connection);
        return new Result(exit, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    private record Result(int exit, String out, String err) {
    }

    private void insertRows(int rows) throws SQLException {
        for (int i = 0; i < rows; i++) {
            insertRow(null);
        }
    }

    private void insertRow(Long id) throws SQLException {
        String sql = id == null
                ? "INSERT INTO calculation (a, b, operator, result) VALUES ('1', '1', 'add', '2')"
                : "INSERT INTO calculation (id, a, b, operator, result) VALUES (?, '1', '1', 'add', '2')";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            if (id != null) {
                insert.setLong(1, id);
            }
            insert.executeUpdate();
        }
    }

    private int count() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM calculation")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private List<Long> ids() throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id FROM calculation")) {
            while (rows.next()) {
                ids.add(rows.getLong(1));
            }
        }
        ids.sort(Comparator.reverseOrder());
        return ids;
    }
}
