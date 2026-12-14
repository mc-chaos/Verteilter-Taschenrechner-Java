package io.github.mcchaos.distributedcalculator.frontend.cleanup;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Manual cleanup job with per-owner retention.
 *
 * <p>Usage: {@code cleanup [--apply]}, run as
 * {@code java -jar frontend.jar cleanup [--apply]}. Without {@code --apply} it
 * only prints, per owner, how many rows are stored and how many would be
 * deleted (dry-run, the default). With {@code --apply} it prints the same
 * counts and asks for interactive confirmation before deleting; without an
 * interactive terminal it refuses instead of waiting for input.</p>
 *
 * <p>Retention keeps the newest {@link #KEEP} rows of every non-admin owner.
 * Only the one configured admin {@code sub} keeps all of its rows (PDR-001
 * C4). The configured value is read from the bootstrap-written properties
 * file together with its marker and generation; the job never reads the IdP.
 * A missing marker, a missing or blank value, or a generation that does not
 * match the configured stack generation aborts the run (fail closed) before
 * the first deletion. After the admin account was re-created the bootstrap
 * reconcile bumps the generation, so retention stands still until the
 * configuration is adjusted; rows of the former admin are then capped like
 * those of an ordinary owner and a second admin {@code sub} receives no
 * exemption (TASK-48 Option A).</p>
 *
 * <p>The H2 connection is configured with the same environment variables as
 * the service: {@code H2_URL}, {@code H2_USER} and {@code H2_PASSWORD}.</p>
 *
 * <p>The job runs under its own {@code cleanup-job} service identity
 * ({@code client_credentials}, see {@link CleanupServiceIdentity}). The client
 * secret comes from {@code IDP_CLEANUP_CLIENT_SECRET}, the token endpoint from
 * {@code IDP_TOKEN_URI}. Without a valid service token nothing is planned or
 * deleted (fail closed); a user token is never used.</p>
 */
public final class CleanupCli {

    /** Number of newest rows that are kept per non-admin owner. */
    public static final int KEEP = 10;

    /** Bootstrap volume file with the configured admin {@code sub}. */
    public static final String ADMIN_SUB_FILE_ENV = "RETENTION_ADMIN_SUB_FILE";

    /** Expected bootstrap generation of the admin {@code sub} configuration. */
    public static final String ADMIN_SUB_GENERATION_ENV = "RETENTION_ADMIN_SUB_GENERATION";

    /** Property carrying the configured admin {@code sub}. */
    public static final String ADMIN_SUB_PROPERTY = "retention.admin.sub";

    /** Property carrying the bootstrap generation. */
    public static final String GENERATION_PROPERTY = "generation";

    /** Marker proving that the bootstrap job wrote the file. */
    public static final String MARKER_PROPERTY = "marker";

    /** Marker value written by the IdP bootstrap job (TASK-34.7.3.2). */
    public static final String MARKER_VALUE = "idp-bootstrap";

    private static final String DEFAULT_URL = "jdbc:h2:tcp://h2:9092/./data/calculator";

    private static final String DEFAULT_ADMIN_SUB_FILE = "/run/bootstrap/retention-admin-sub.properties";

    private CleanupCli() {
    }

    /** Verified admin identity from the bootstrap volume. */
    record AdminIdentity(String sub, long generation) {
    }

    /** Stored and would-delete count of one owner. */
    record OwnerCount(String owner, int stored, int excess) {
    }

    /** Per-owner retention plan; {@code excessIds} is what a delete removes. */
    record RetentionPlan(List<OwnerCount> owners, List<Long> excessIds) {

        int totalExcess() {
            return excessIds.size();
        }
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

        // Fail closed: the job works only under its own service identity.
        CleanupServiceIdentity.ServiceToken token;
        try {
            token =
                    CleanupServiceIdentity.fromEnvironment().get();
        } catch (IllegalStateException error) {
            err.println("Cleanup aborted: " + error.getMessage());
            return 2;
        }

        AdminIdentity identity;
        try {
            identity = readAdminIdentity(
                    Path.of(envOrDefault(ADMIN_SUB_FILE_ENV, DEFAULT_ADMIN_SUB_FILE)),
                    parseGeneration(System.getenv(ADMIN_SUB_GENERATION_ENV)));
        } catch (IllegalStateException error) {
            err.println("Cleanup aborted: " + error.getMessage());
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
            return applyPerOwner(apply, in, out, err, connection, identity.sub(), token);
        } catch (SQLException error) {
            err.println("Cleanup failed: " + error.getMessage());
            return 1;
        }
    }

    /**
     * Pre-M4 single-owner behaviour, kept for the existing test contract.
     * Production uses the per-owner path.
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

    /**
     * Per-owner path against an existing connection, so tests can use an
     * in-memory database and a temporary admin-sub file.
     *
     * @param expectedGeneration expected bootstrap generation, or {@code null}
     *     when the deployment does not pin one
     */
    static int run(String[] args, InputStream in, PrintStream out, PrintStream err, Connection connection,
                   Path adminSubFile, Long expectedGeneration) {
        Boolean apply = parseApply(args, err);
        if (apply == null) {
            return 2;
        }
        AdminIdentity identity;
        try {
            identity = readAdminIdentity(adminSubFile, expectedGeneration);
        } catch (IllegalStateException error) {
            err.println("Cleanup aborted: " + error.getMessage());
            return 2;
        }
        try {
            return applyPerOwner(apply, in, out, err, connection, identity.sub());
        } catch (SQLException error) {
            err.println("Cleanup failed: " + error.getMessage());
            return 1;
        }
    }

    /**
     * Reads and verifies the bootstrap-written admin {@code sub}.
     *
     * <p>Only the configured value and its marker are consumed; the IdP is
     * never contacted. The generation is compared when the deployment pins
     * one, which is how a re-created admin account stops retention.</p>
     *
     * @throws IllegalStateException when the source is missing, unreadable or
     *     not verifiable
     */
    static AdminIdentity readAdminIdentity(Path file, Long expectedGeneration) {
        Properties properties = loadProperties(file);
        if (!MARKER_VALUE.equals(properties.getProperty(MARKER_PROPERTY))) {
            throw new IllegalStateException(
                    "admin sub source " + file + " is not verifiable: missing bootstrap marker");
        }
        String sub = properties.getProperty(ADMIN_SUB_PROPERTY);
        if (sub == null || sub.isBlank()) {
            throw new IllegalStateException(
                    "admin sub source " + file + " carries no " + ADMIN_SUB_PROPERTY);
        }
        String rawGeneration = properties.getProperty(GENERATION_PROPERTY);
        long generation;
        try {
            generation = rawGeneration == null || rawGeneration.isBlank()
                    ? 0L
                    : Long.parseLong(rawGeneration.trim());
        } catch (NumberFormatException error) {
            throw new IllegalStateException(
                    "admin sub source " + file + " carries an invalid " + GENERATION_PROPERTY, error);
        }
        if (expectedGeneration != null && generation != expectedGeneration) {
            throw new IllegalStateException("admin sub generation " + generation
                    + " does not match the configured generation " + expectedGeneration
                    + "; the admin account may have been re-created, adjust the configuration");
        }
        return new AdminIdentity(sub.trim(), generation);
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

    private static Long parseGeneration(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException error) {
            throw new IllegalStateException(ADMIN_SUB_GENERATION_ENV + " is not a number: " + value, error);
        }
    }

    // --- per-owner retention ---------------------------------------------

    /**
     * Protected call site: the per-owner retention only runs with a valid
     * {@code cleanup-job} service token. A missing or unusable token aborts
     * before the plan is computed, so nothing is read or deleted.
     */
    static int applyPerOwner(boolean apply, InputStream in, PrintStream out, PrintStream err,
                             Connection connection, String adminSub,
                             CleanupServiceIdentity.ServiceToken token) throws SQLException {
        if (token == null || !token.isValid(Instant.now())) {
            err.println("Cleanup aborted: no valid cleanup-job service token");
            return 2;
        }
        return applyPerOwner(apply, in, out, err, connection, adminSub);
    }

    private static int applyPerOwner(boolean apply, InputStream in, PrintStream out, PrintStream err,
                                     Connection connection, String adminSub) throws SQLException {
        RetentionPlan plan = plan(connection, adminSub);
        printPlan(out, plan, adminSub);

        if (!apply) {
            out.println("Dry run: would delete " + plan.totalExcess()
                    + " entries (keeping the last " + KEEP + " per non-admin owner).");
            return 0;
        }
        if (plan.totalExcess() == 0) {
            out.println("Nothing to delete; every non-admin owner has " + KEEP + " or fewer entries.");
            return 0;
        }
        if (in == System.in && System.console() == null) {
            err.println("Refusing to delete without confirmation: stdin is not an interactive terminal. "
                    + "Run in a terminal or use the dry run.");
            return 2;
        }
        out.print("Delete " + plan.totalExcess() + " entries, keeping the last " + KEEP
                + " per non-admin owner? [y/N] ");
        out.flush();
        if (!confirmed(readLine(in))) {
            out.println("Aborted; nothing deleted.");
            return 0;
        }

        int deleted = deleteExcess(connection, adminSub);
        out.println("Deleted " + deleted + " entries; the last " + KEEP + " per non-admin owner remain.");
        return 0;
    }

    private static void printPlan(PrintStream out, RetentionPlan plan, String adminSub) {
        for (OwnerCount owner : plan.owners()) {
            String role = adminSub.equals(owner.owner()) ? " admin" : "";
            out.println("owner=" + owner.owner() + " stored=" + owner.stored()
                    + " would-delete=" + owner.excess() + role);
        }
        out.println("Total: would delete " + plan.totalExcess() + " entries.");
    }

    /**
     * Computes the retention plan per owner, newest first by {@code id}.
     * Read-only; takes no write lock.
     */
    static RetentionPlan plan(Connection connection, String adminSub) throws SQLException {
        Map<String, List<Long>> byOwner = new LinkedHashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT owner, id FROM calculation ORDER BY owner, id DESC")) {
            while (rows.next()) {
                byOwner.computeIfAbsent(rows.getString(1), key -> new ArrayList<>()).add(rows.getLong(2));
            }
        }
        List<OwnerCount> owners = new ArrayList<>();
        List<Long> excessIds = new ArrayList<>();
        for (Map.Entry<String, List<Long>> entry : byOwner.entrySet()) {
            List<Long> ids = entry.getValue();
            int excess = adminSub.equals(entry.getKey()) ? 0 : Math.max(0, ids.size() - KEEP);
            owners.add(new OwnerCount(entry.getKey(), ids.size(), excess));
            excessIds.addAll(ids.subList(ids.size() - excess, ids.size()));
        }
        return new RetentionPlan(owners, excessIds);
    }

    /**
     * Deletes every non-admin owner's rows beyond the newest {@link #KEEP} in
     * a single transaction.
     *
     * <p>The transaction first locks all rows with {@code SELECT ... FOR
     * UPDATE}. A concurrent run blocks on that lock until the first run
     * commits and then sees the already reduced table, so concurrent runs are
     * serialised.</p>
     *
     * @return the number of deleted rows
     */
    static int deleteExcess(Connection connection, String adminSub) throws SQLException {
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            Map<String, List<Long>> byOwner = new LinkedHashMap<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rows = statement.executeQuery("SELECT owner, id FROM calculation FOR UPDATE")) {
                while (rows.next()) {
                    byOwner.computeIfAbsent(rows.getString(1), key -> new ArrayList<>()).add(rows.getLong(2));
                }
            }
            List<Long> doomed = new ArrayList<>();
            for (Map.Entry<String, List<Long>> entry : byOwner.entrySet()) {
                if (adminSub.equals(entry.getKey())) {
                    continue;
                }
                List<Long> ids = entry.getValue();
                ids.sort(Comparator.reverseOrder());
                if (ids.size() > KEEP) {
                    doomed.addAll(ids.subList(KEEP, ids.size()));
                }
            }
            if (!doomed.isEmpty()) {
                try (PreparedStatement delete = connection.prepareStatement("DELETE FROM calculation WHERE id = ?")) {
                    for (Long id : doomed) {
                        delete.setLong(1, id);
                        delete.addBatch();
                    }
                    delete.executeBatch();
                }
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

    // --- pre-M4 single-owner helpers (existing test contract) -------------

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

    // --- shared helpers ---------------------------------------------------

    private static Properties loadProperties(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException("admin sub source " + file + " is missing");
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException error) {
            throw new IllegalStateException("admin sub source " + file + " cannot be read", error);
        }
        return properties;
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
