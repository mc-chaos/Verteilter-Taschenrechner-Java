package io.github.mcchaos.distributedcalculator.db.trigger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Restricts a frontend update to a supersede of a done or error row into a
 * timeout row, with only {@code status}, {@code result}, {@code error_code}
 * and {@code resolved_at} changed.
 *
 * <p>{@code CREATE TRIGGER FRONTEND_CALC_TIMEOUT_UPD BEFORE UPDATE ON
 * calculation FOR EACH ROW CALL
 * 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendTimeoutUpdateTrigger';}</p>
 */
public final class FrontendTimeoutUpdateTrigger extends AbstractFrontendTrigger {

    private static final String[] IMMUTABLE =
            {"ID", "A", "B", "OPERATOR", "CREATED_AT", "OWNER", "CORRELATION_ID"};

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        if (!isFrontendSession(conn)) {
            return;
        }
        Object oldStatus = oldRow[column("STATUS")];
        if (!("done".equals(oldStatus) || "error".equals(oldStatus))) {
            throw new SQLException("frontend timeout supersede: only done or error rows");
        }
        if (!"timeout".equals(newRow[column("STATUS")])) {
            throw new SQLException("frontend timeout supersede: status must be timeout");
        }
        if (newRow[column("RESULT")] != null) {
            throw new SQLException("frontend timeout supersede: result must be null");
        }
        if (!"TIMEOUT".equals(newRow[column("ERROR_CODE")])) {
            throw new SQLException("frontend timeout supersede: error_code must be TIMEOUT");
        }
        if (newRow[column("RESOLVED_AT")] == null) {
            throw new SQLException("frontend timeout supersede: resolved_at is required");
        }
        for (String name : IMMUTABLE) {
            int position = column(name);
            if (!Objects.equals(oldRow[position], newRow[position])) {
                throw new SQLException("frontend timeout supersede: " + name + " is immutable");
            }
        }
    }
}
