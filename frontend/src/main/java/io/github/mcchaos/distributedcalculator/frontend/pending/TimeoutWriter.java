package io.github.mcchaos.distributedcalculator.frontend.pending;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists the frontend timeout decision in H2 (DH section 3, item 3).
 *
 * <p>The write is one transaction: it supersedes an existing backend
 * {@code done} or {@code error} row for the correlation ID, or inserts the
 * timeout row when none exists. Both statements are guarded by the
 * correlation ID and the owner armed at submit time; the database role of
 * TASK-34.7.3.3 enforces the shape and forbids a delete.</p>
 *
 * <p>No value comes from a reply: at expiry none was consumed. The operands
 * and the owner are the values armed with the submission.</p>
 */
@Component
public class TimeoutWriter {

    static final String TIMEOUT = "TIMEOUT";

    private static final String SUPERSEDE = "UPDATE calculation"
            + " SET status = 'timeout', result = NULL, error_code = 'TIMEOUT', resolved_at = ?"
            + " WHERE correlation_id = ? AND owner = ? AND status IN ('done', 'error')";

    private static final String INSERT = "INSERT INTO calculation"
            + " (a, b, operator, result, error_code, status, correlation_id, owner, resolved_at)"
            + " VALUES (?, ?, ?, NULL, 'TIMEOUT', 'timeout', ?, ?, ?)";

    private final JdbcTemplate jdbcTemplate;

    public TimeoutWriter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Records the timeout for one armed submission.
     *
     * @param correlationId the correlation ID armed with the submission
     * @param owner the principal {@code sub} armed at submit time
     * @param a the validated first operand
     * @param b the validated second operand
     * @param operator the validated operator
     * @param decidedAt the expiry decision time
     */
    @Transactional
    public void record(String correlationId,
                       String owner,
                       String a,
                       String b,
                       String operator,
                       Instant decidedAt) {
        Timestamp resolvedAt = Timestamp.from(decidedAt);
        if (supersede(correlationId, owner, resolvedAt) > 0) {
            return;
        }
        try {
            jdbcTemplate.update(INSERT, a, b, operator, correlationId, owner, resolvedAt);
        } catch (DuplicateKeyException backendRowLandedFirst) {
            // The backend row won the unique constraint race; supersede it.
            supersede(correlationId, owner, resolvedAt);
        }
    }

    private int supersede(String correlationId, String owner, Timestamp resolvedAt) {
        return jdbcTemplate.update(SUPERSEDE, resolvedAt, correlationId, owner);
    }
}
