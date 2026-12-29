package io.github.mcchaos.distributedcalculator.frontend.history;

import io.github.mcchaos.distributedcalculator.frontend.pending.PendingResults;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Reads the calculation history and persisted results and stores timeout rows.
 */
@Repository
public class HistoryRepository {

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;

    public HistoryRepository(JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public List<HistoryRow> findLatest() {
        return jdbcTemplate.query(
                "SELECT id, a, b, operator, result, status, correlation_id, owner "
                        + "FROM calculation ORDER BY id DESC LIMIT 10",
                (rs, rowNum) -> new HistoryRow(
                        rs.getLong("id"),
                        rs.getString("a"),
                        rs.getString("b"),
                        rs.getString("operator"),
                        rs.getString("result"),
                        rs.getString("status"),
                        rs.getString("correlation_id"),
                        rs.getString("owner")));
    }

    public StoredResult findByCorrelationId(String correlationId) {
        List<StoredResult> rows = jdbcTemplate.query(
                "SELECT result, status, error_code, resolved_at FROM calculation "
                        + "WHERE correlation_id = ?",
                (rs, rowNum) -> new StoredResult(
                        rs.getString("result"),
                        rs.getString("status"),
                        rs.getString("error_code"),
                        rs.getTimestamp("resolved_at")),
                correlationId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public void saveTimeout(PendingResults.Snapshot snapshot, String correlationId) {
        Timestamp createdAt = Timestamp.from(snapshot.createdAt());
        Timestamp resolvedAt = Timestamp.from(snapshot.resolvedAt());
        transactionTemplate.executeWithoutResult(status -> {
            try {
                jdbcTemplate.update(
                        "INSERT INTO calculation "
                                + "(a, b, operator, result, error_code, created_at, owner, status, "
                                + "correlation_id, resolved_at) "
                                + "VALUES (?, ?, ?, NULL, ?, ?, NULL, 'timeout', ?, ?)",
                        snapshot.a(),
                        snapshot.b(),
                        snapshot.operator(),
                        PendingResults.TIMEOUT,
                        createdAt,
                        correlationId,
                        resolvedAt);
            } catch (DataIntegrityViolationException duplicate) {
                jdbcTemplate.update(
                        "UPDATE calculation SET status = 'timeout', result = NULL, "
                                + "error_code = ?, resolved_at = ? WHERE correlation_id = ?",
                        PendingResults.TIMEOUT,
                        resolvedAt,
                        correlationId);
            }
        });
    }

    public static boolean withinGrace(Timestamp resolvedAt, Instant now) {
        return resolvedAt != null
                && !resolvedAt.toInstant().isBefore(now.minus(PendingResults.GRACE));
    }
}
