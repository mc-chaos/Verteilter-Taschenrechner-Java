package io.github.mcchaos.distributedcalculator.frontend.history;

import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels.HistoryEntry;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Reads the stored calculations under the read rule of DH section 4.
 *
 * <p>The caller's principal and admin flag are bound as query parameters, so
 * authorisation is part of the query and not a read followed by an
 * application-side check (VC-H4).</p>
 */
@Repository
public class HistoryRepository {

    /** Grace window of stored {@code timeout} rows (VC-H6). */
    static final long TIMEOUT_GRACE_SECONDS = 60;

    private static final String COLUMNS =
            "id, a, b, operator, result, status, correlation_id, owner";

    private static final String OWN_HISTORY = "SELECT " + COLUMNS
            + " FROM calculation WHERE owner = ? ORDER BY id DESC LIMIT 10";

    /**
     * Union of the newest 10 per owner, newest first, without an outer limit
     * (VC-H2, decision S6).
     */
    private static final String ADMIN_HISTORY = "SELECT " + COLUMNS
            + " FROM (SELECT " + COLUMNS + ", ROW_NUMBER() OVER ("
            + "PARTITION BY owner ORDER BY id DESC) AS rn FROM calculation)"
            + " WHERE rn <= 10 ORDER BY id DESC";

    /**
     * One atomic predicate: the owner branch with the stored timeout grace, or
     * the admin branch for foreign done/error rows (DH section 4.3).
     */
    private static final String READABLE = "SELECT a, b, operator, result, status,"
            + " error_code, correlation_id, owner FROM calculation"
            + " WHERE correlation_id = ?"
            + " AND ((owner = ? AND (status <> 'timeout' OR resolved_at >= ?))"
            + " OR (? AND status IN ('done', 'error')))";

    private final JdbcTemplate jdbcTemplate;

    public HistoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Stored row as read by the single-result predicate. */
    public record StoredResult(String a, String b, String operator, String result,
                               String status, String errorCode, String correlationId,
                               String owner) {
    }

    /** Newest entries visible to the caller: own rows, or the admin union. */
    public List<HistoryEntry> findHistory(String callerSub, boolean admin) {
        if (admin) {
            return jdbcTemplate.query(ADMIN_HISTORY, (row, index) -> new HistoryEntry(
                    row.getLong("id"),
                    row.getString("a"),
                    row.getString("b"),
                    row.getString("operator"),
                    row.getString("result"),
                    row.getString("status"),
                    row.getString("correlation_id"),
                    row.getString("owner")));
        }
        return jdbcTemplate.query(OWN_HISTORY, (row, index) -> new HistoryEntry(
                row.getLong("id"),
                row.getString("a"),
                row.getString("b"),
                row.getString("operator"),
                row.getString("result"),
                row.getString("status"),
                row.getString("correlation_id"),
                row.getString("owner")), callerSub);
    }

    /**
     * Stored row readable by the caller, or empty for the uniform 404 case.
     *
     * @param now server-bound request time, the base of the 60 s grace
     */
    public Optional<StoredResult> findReadable(String correlationId, String callerSub,
                                               boolean admin, Instant now) {
        Instant cutoff = now.minusSeconds(TIMEOUT_GRACE_SECONDS);
        List<StoredResult> rows = jdbcTemplate.query(READABLE, (row, index) ->
                new StoredResult(
                        row.getString("a"),
                        row.getString("b"),
                        row.getString("operator"),
                        row.getString("result"),
                        row.getString("status"),
                        row.getString("error_code"),
                        row.getString("correlation_id"),
                        row.getString("owner")),
                correlationId, callerSub, Timestamp.from(cutoff), admin);
        return rows.stream().findFirst();
    }
}
