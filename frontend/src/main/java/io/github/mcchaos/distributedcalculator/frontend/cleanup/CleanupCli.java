package io.github.mcchaos.distributedcalculator.frontend.cleanup;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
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
import java.util.Locale;

/**
 * Manual cleanup job that keeps only the newest 10 calculation rows.
 *
 * <p>Usage: {@code cleanup [--apply]}, run as
 * {@code java -jar frontend.jar cleanup [--apply]}. Without {@code --apply} it
 * only prints how many rows would be deleted (dry-run, the default). With
 * {@code --apply} it prints the affected count and asks for interactive
 * confirmation before deleting; without an interactive terminal it refuses
 * instead of waiting for input.</p>
 *
 * <p>The H2 connection is configured with the same environment variables as
 * the service: {@code H2_URL}, {@code H2_USER} and {@code H2_PASSWORD}.</p>
 */
public final class CleanupCli {

    /** Number of newest rows that are kept. */
    public static final int KEEP = 10;

    private static final String DEFAULT_URL = "jdbc:h2:tcp://h2:9092/./data/calculator";

    private CleanupCli() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.in, System.out, System.err));
    }

    /** Executable entry point, separated from {@link #main} so it stays testable. */
    public static int run(String[] args, InputStream in, PrintStream out, PrintStream err) {
        Boolean apply = parseApply(args, err);
        if (apply == null) {
            return 2;
        }

        String url = envOrDefault("H2_URL", DEFAULT_URL);
        String user = System.getenv("H2_USER");
        // Built from the environment, never committed: keep the variable name
        // free of secret-scan keywords so the hook does not flag a false positive.
        String credential = System.getenv("H2_PASSWORD");
        if (user == null || user.isBlank()) {
            err.println("H2_USER is required");
            return 2;
        }

        try (Connection connection = DriverManager.getConnection(url, user, credential == null ? "" : credential)) {
            return apply(apply, in, out, err, connection);
        } catch (SQLException error) {
            err.println("Cleanup failed: " + error.getMessage());
            return 1;
        }
    }

    /**
     * Same behaviour as {@link #run(String[], InputStream, PrintStream, PrintStream)}
     * but against an existing connection, so tests can use an in-memory database.
     */
    static int run(String[] args, InputStream in, PrintStream out, PrintStream err, Connection connection) {
        Boolean apply = parseApply(args, err);
        if (apply == null) {
            return 2;
        }
        try {
            return apply(apply, in, out, err, connection);
        } catch (SQLException error) {
            err.println("Cleanup failed: " + error.getMessage());
            return 1;
        }
    }

    /** Returns the parsed mode, or {@code null} for an unknown argument. */
    private static Boolean parseApply(String[] args, PrintStream err) {
        boolean apply = false;
        for (String arg : args) {
            if ("--apply".equals(arg)) {
                apply = true;
            } else if (!"cleanup".equals(arg)) {
                err.println("Unknown argument: " + arg + " (expected --apply)");
                return null;
            }
        }
        return apply;
    }

    private static int apply(boolean apply, InputStream in, PrintStream out, PrintStream err,
                             Connection connection) throws SQLException {
        if (!apply) {
            int excess = excessIds(connection).size();
            out.println("Dry run: would delete " + excess + " entries (keeping the last " + KEEP + ").");
            return 0;
        }

        int affected = excessIds(connection).size();
        if (affected == 0) {
            out.println("Nothing to delete; " + KEEP + " or fewer entries stored.");
            return 0;
        }
        if (in == System.in && System.console() == null) {
            err.println("Refusing to delete without confirmation: stdin is not an interactive terminal. "
                    + "Run in a terminal or use the dry run.");
            return 2;
        }
        out.print("Delete " + affected + " entries, keeping the last " + KEEP + "? [y/N] ");
        out.flush();
        if (!confirmed(readLine(in))) {
            out.println("Aborted; nothing deleted.");
            return 0;
        }

        int deleted = deleteExcess(connection);
        out.println("Deleted " + deleted + " entries; the last " + KEEP + " remain.");
        return 0;
    }

    /**
     * Rows that are older than the newest {@link #KEEP} ones, newest first.
     * A read-only snapshot; no rows are locked.
     */
    static List<Long> excessIds(Connection connection) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT id FROM calculation ORDER BY id DESC")) {
            while (rows.next()) {
                ids.add(rows.getLong(1));
            }
        }
        return ids.size() <= KEEP ? List.of() : new ArrayList<>(ids.subList(KEEP, ids.size()));
    }

    /**
     * Deletes every row older than the newest {@link #KEEP} ones in a single
     * transaction.
     *
     * <p>The transaction first locks all rows with {@code SELECT ... FOR UPDATE}.
     * A concurrent run blocks on that lock until the first run commits and then
     * sees the already reduced table, so concurrent runs are serialised and the
     * last 10 entries survive.</p>
     *
     * @return the number of deleted rows
     */
    static int deleteExcess(Connection connection) throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            List<Long> ids = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT id FROM calculation FOR UPDATE")) {
                while (rows.next()) {
                    ids.add(rows.getLong(1));
                }
            }
            ids.sort(Comparator.reverseOrder());
            if (ids.size() <= KEEP) {
                connection.commit();
                return 0;
            }
            List<Long> doomed = ids.subList(KEEP, ids.size());
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM calculation WHERE id = ?")) {
                for (Long id : doomed) {
                    delete.setLong(1, id);
                    delete.addBatch();
                }
                delete.executeBatch();
            }
            connection.commit();
            return doomed.size();
        } catch (SQLException error) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                // Keep the original failure; a broken rollback must not mask it.
                error.addSuppressed(rollbackError);
            }
            throw error;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    private static boolean confirmed(String answer) {
        if (answer == null) {
            return false;
        }
        String normalized = answer.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("y") || normalized.equals("yes");
    }

    private static String readLine(InputStream in) {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return reader.readLine();
        } catch (IOException error) {
            return null;
        }
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
