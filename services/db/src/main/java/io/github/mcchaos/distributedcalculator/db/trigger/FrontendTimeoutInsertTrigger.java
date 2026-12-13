package io.github.mcchaos.distributedcalculator.db.trigger;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Restricts a frontend insert to the timeout row shape.
 *
 * <p>{@code CREATE TRIGGER FRONTEND_CALC_TIMEOUT_INS BEFORE INSERT ON
 * calculation FOR EACH ROW CALL
 * 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendTimeoutInsertTrigger';}</p>
 */
public final class FrontendTimeoutInsertTrigger extends AbstractFrontendTrigger {

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        if (!isFrontendSession(conn)) {
            return;
        }
        if (!"timeout".equals(newRow[column("STATUS")])) {
            throw new SQLException("frontend timeout insert: status must be timeout");
        }
        if (newRow[column("RESULT")] != null) {
            throw new SQLException("frontend timeout insert: result must be null");
        }
        if (!"TIMEOUT".equals(newRow[column("ERROR_CODE")])) {
            throw new SQLException("frontend timeout insert: error_code must be TIMEOUT");
        }
        if (newRow[column("RESOLVED_AT")] == null) {
            throw new SQLException("frontend timeout insert: resolved_at is required");
        }
        if (newRow[column("OWNER")] == null) {
            throw new SQLException("frontend timeout insert: owner is required");
        }
        if (newRow[column("CORRELATION_ID")] == null) {
            throw new SQLException("frontend timeout insert: correlation_id is required");
        }
    }
}
