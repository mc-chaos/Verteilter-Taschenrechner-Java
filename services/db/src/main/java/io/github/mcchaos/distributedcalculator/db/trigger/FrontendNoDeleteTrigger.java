package io.github.mcchaos.distributedcalculator.db.trigger;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Defence in depth against a frontend delete (the role also has no DELETE
 * grant).
 *
 * <p>{@code CREATE TRIGGER FRONTEND_CALC_NO_DEL BEFORE DELETE ON calculation
 * FOR EACH ROW CALL
 * 'io.github.mcchaos.distributedcalculator.db.trigger.FrontendNoDeleteTrigger';}</p>
 */
public final class FrontendNoDeleteTrigger extends AbstractFrontendTrigger {

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        if (isFrontendSession(conn)) {
            throw new SQLException("frontend delete is not allowed");
        }
    }
}
