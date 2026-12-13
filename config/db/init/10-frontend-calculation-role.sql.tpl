-- Frontend calculation DB role with enforced timeout write scope.
--
-- TASK-34.7.3.3. H2 2.5.252 has table-level rights only: there is no
-- grantable EXECUTE right and no column-level grant, and an alias runs with
-- the caller's rights. The enforceable boundary is therefore a restricted
-- grant plus BEFORE triggers; see config/db/README.md.
--
-- __FRONTEND_DB_PASSWORD__ is replaced at provisioning time from the
-- unversioned secret source. No secret value is stored here (I7).
-- The password must not contain a single quote.
--
-- Requires the extended schema of TASK-34.7.7.1. Run as the H2 admin.

CREATE USER IF NOT EXISTS FRONTEND_CALC PASSWORD '__FRONTEND_DB_PASSWORD__';
ALTER USER FRONTEND_CALC SET PASSWORD '__FRONTEND_DB_PASSWORD__';

-- Read for history and result polling; write only the timeout row.
-- No DELETE right (revoked for idempotence if an earlier run granted it).
GRANT SELECT, INSERT, UPDATE ON calculation TO FRONTEND_CALC;
REVOKE DELETE ON calculation FROM FRONTEND_CALC;

DROP TRIGGER IF EXISTS FRONTEND_CALC_TIMEOUT_INS;
CREATE TRIGGER FRONTEND_CALC_TIMEOUT_INS BEFORE INSERT ON calculation FOR EACH ROW AS $$
org.h2.api.Trigger create() {
    return new org.h2.api.Trigger() {
        private java.util.Map<String, Integer> cols = new java.util.HashMap<>();
        private int col(String name) { return cols.get(name); }
        public void init(java.sql.Connection c, String schema, String trigger, String table, boolean before, int type) throws java.sql.SQLException {
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                    "SELECT COLUMN_NAME, ORDINAL_POSITION FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
                ps.setString(1, schema);
                ps.setString(2, table);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        cols.put(rs.getString(1).toUpperCase(java.util.Locale.ROOT), rs.getInt(2) - 1);
                    }
                }
            }
        }
        public void close() {}
        public void fire(java.sql.Connection c, Object[] o, Object[] n) throws java.sql.SQLException {
            if (!"FRONTEND_CALC".equalsIgnoreCase(c.getMetaData().getUserName())) return;
            if (!"timeout".equals(n[col("STATUS")])) throw new java.sql.SQLException("frontend timeout insert: status must be timeout");
            if (n[col("RESULT")] != null) throw new java.sql.SQLException("frontend timeout insert: result must be null");
            if (!"TIMEOUT".equals(n[col("ERROR_CODE")])) throw new java.sql.SQLException("frontend timeout insert: error_code must be TIMEOUT");
            if (n[col("RESOLVED_AT")] == null) throw new java.sql.SQLException("frontend timeout insert: resolved_at is required");
            if (n[col("OWNER")] == null) throw new java.sql.SQLException("frontend timeout insert: owner is required");
            if (n[col("CORRELATION_ID")] == null) throw new java.sql.SQLException("frontend timeout insert: correlation_id is required");
        }
    };
}
$$;

DROP TRIGGER IF EXISTS FRONTEND_CALC_TIMEOUT_UPD;
CREATE TRIGGER FRONTEND_CALC_TIMEOUT_UPD BEFORE UPDATE ON calculation FOR EACH ROW AS $$
org.h2.api.Trigger create() {
    return new org.h2.api.Trigger() {
        private java.util.Map<String, Integer> cols = new java.util.HashMap<>();
        private int col(String name) { return cols.get(name); }
        public void init(java.sql.Connection c, String schema, String trigger, String table, boolean before, int type) throws java.sql.SQLException {
            try (java.sql.PreparedStatement ps = c.prepareStatement(
                    "SELECT COLUMN_NAME, ORDINAL_POSITION FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
                ps.setString(1, schema);
                ps.setString(2, table);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        cols.put(rs.getString(1).toUpperCase(java.util.Locale.ROOT), rs.getInt(2) - 1);
                    }
                }
            }
        }
        public void close() {}
        public void fire(java.sql.Connection c, Object[] o, Object[] n) throws java.sql.SQLException {
            if (!"FRONTEND_CALC".equalsIgnoreCase(c.getMetaData().getUserName())) return;
            Object oldStatus = o[col("STATUS")];
            if (!("done".equals(oldStatus) || "error".equals(oldStatus))) throw new java.sql.SQLException("frontend timeout supersede: only done or error rows");
            if (!"timeout".equals(n[col("STATUS")])) throw new java.sql.SQLException("frontend timeout supersede: status must be timeout");
            if (n[col("RESULT")] != null) throw new java.sql.SQLException("frontend timeout supersede: result must be null");
            if (!"TIMEOUT".equals(n[col("ERROR_CODE")])) throw new java.sql.SQLException("frontend timeout supersede: error_code must be TIMEOUT");
            if (n[col("RESOLVED_AT")] == null) throw new java.sql.SQLException("frontend timeout supersede: resolved_at is required");
            for (String immutable : new String[]{"ID", "A", "B", "OPERATOR", "CREATED_AT", "OWNER", "CORRELATION_ID"}) {
                int i = col(immutable);
                if (!java.util.Objects.equals(o[i], n[i])) throw new java.sql.SQLException("frontend timeout supersede: " + immutable + " is immutable");
            }
        }
    };
}
$$;

DROP TRIGGER IF EXISTS FRONTEND_CALC_NO_DEL;
CREATE TRIGGER FRONTEND_CALC_NO_DEL BEFORE DELETE ON calculation FOR EACH ROW AS $$
org.h2.api.Trigger create() {
    return new org.h2.api.Trigger() {
        public void init(java.sql.Connection c, String s, String t, String tb, boolean b, int ty) {}
        public void close() {}
        public void fire(java.sql.Connection c, Object[] o, Object[] n) throws java.sql.SQLException {
            if ("FRONTEND_CALC".equalsIgnoreCase(c.getMetaData().getUserName())) throw new java.sql.SQLException("frontend delete is not allowed");
        }
    };
}
$$;
