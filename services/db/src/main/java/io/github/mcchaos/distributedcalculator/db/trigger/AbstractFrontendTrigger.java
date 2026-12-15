package io.github.mcchaos.distributedcalculator.db.trigger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.h2.api.Trigger;

/**
 * Shared column lookup and session check for the frontend calculation
 * triggers of TASK-34.7.3.3.
 *
 * <p>The triggers act only for the {@code FRONTEND_CALC} database session;
 * the backend ({@code sa}) is unaffected.</p>
 */
abstract class AbstractFrontendTrigger implements Trigger {

    private final Map<String, Integer> columnPositions = new HashMap<>();

    @Override
    public void init(Connection conn, String schema, String triggerName, String tableName,
            boolean before, int type) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(
                "SELECT COLUMN_NAME, ORDINAL_POSITION FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    columnPositions.put(
                            result.getString(1).toUpperCase(Locale.ROOT), result.getInt(2) - 1);
                }
            }
        }
    }

    @Override
    public void close() {
        // Nothing to release.
    }

    protected final int column(String name) {
        Integer position = columnPositions.get(name);
        if (position == null) {
            throw new IllegalStateException("calculation column not found: " + name);
        }
        return position;
    }

    protected static boolean isFrontendSession(Connection conn) throws SQLException {
        return "FRONTEND_CALC".equalsIgnoreCase(conn.getMetaData().getUserName());
    }
}
