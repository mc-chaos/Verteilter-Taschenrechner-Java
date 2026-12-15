package io.github.mcchaos.distributedcalculator.backend.migration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Reads the admin {@code sub} that the IdP bootstrap job (TASK-34.7.3.2)
 * wrote into the unversioned bootstrap volume.
 *
 * <p>The value is only trusted together with the bootstrap marker: a file
 * without the marker, without the value, or with a blank value is treated as
 * unverifiable and the caller fails closed (VC-H1).</p>
 */
public final class AdminSubSource {

    /** Property written by the bootstrap job. */
    public static final String PROPERTY = "retention.admin.sub";

    /** Marker proving that a bootstrap run wrote the file. */
    public static final String MARKER_PROPERTY = "marker";

    public static final String MARKER_VALUE = "idp-bootstrap";

    private final Path file;

    public AdminSubSource(Path file) {
        this.file = file;
    }

    /**
     * Returns the configured admin {@code sub}.
     *
     * @throws IllegalStateException when the source is missing, unreadable or
     *     not verifiable
     */
    public String resolve() {
        Properties properties = load();
        String marker = properties.getProperty(MARKER_PROPERTY);
        if (!MARKER_VALUE.equals(marker)) {
            throw new IllegalStateException(
                    "admin sub source " + file + " is not verifiable: missing bootstrap marker");
        }
        String sub = properties.getProperty(PROPERTY);
        if (sub == null || sub.isBlank()) {
            throw new IllegalStateException(
                    "admin sub source " + file + " carries no " + PROPERTY);
        }
        return sub.trim();
    }

    private Properties load() {
        if (!Files.isRegularFile(file)) {
            throw new IllegalStateException("admin sub source " + file + " is missing");
        }
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("admin sub source " + file + " cannot be read", e);
        }
        return properties;
    }
}
