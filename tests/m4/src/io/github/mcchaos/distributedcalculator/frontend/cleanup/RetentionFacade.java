package io.github.mcchaos.distributedcalculator.frontend.cleanup;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;

/**
 * Test facade over the package-private retention entry points.
 *
 * <p>Lives in the cleanup package so the harness under {@code tests/} can drive
 * the real implementation without touching product code.</p>
 */
public final class RetentionFacade {

    private RetentionFacade() {
    }

    /** Result of one cleanup run. */
    public record Run(int exit, String out, String err) {
    }

    public static Run run(Connection connection, Path adminFile, Long expectedGeneration,
                          boolean apply, String input) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        InputStream in = new ByteArrayInputStream(
                input == null ? new byte[0] : input.getBytes(StandardCharsets.UTF_8));
        String[] args = apply ? new String[] {"cleanup", "--apply"} : new String[] {"cleanup"};
        int exit = CleanupCli.run(args, in, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8), connection, adminFile,
                expectedGeneration);
        return new Run(exit, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    /** Deletes the excess rows for the given admin sub on an open connection. */
    public static int deleteExcess(Connection connection, String adminSub) throws Exception {
        return CleanupCli.deleteExcess(connection, adminSub);
    }

    /** Computes the planned excess count for the given admin sub. */
    public static int plannedExcess(Connection connection, String adminSub) throws Exception {
        return CleanupCli.plan(connection, adminSub).totalExcess();
    }
}
