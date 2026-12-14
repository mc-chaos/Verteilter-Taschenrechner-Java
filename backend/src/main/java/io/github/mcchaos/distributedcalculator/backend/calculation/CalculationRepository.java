package io.github.mcchaos.distributedcalculator.backend.calculation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Stores every calculation in H2, resolved before the reply is published.
 *
 * <p>Each row carries the owner from the validated token, the resolved
 * {@code status}, the correlation ID of the request and the resolution
 * time. A {@code done} row carries the result and no error code; an
 * {@code error} row carries a null result and the business error code
 * (DH section 2.3).</p>
 */
@Repository
public class CalculationRepository {

    private static final String INSERT = "INSERT INTO calculation"
            + " (a, b, operator, result, owner, status, correlation_id, error_code, resolved_at)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";

    private final JdbcTemplate jdbcTemplate;

    public CalculationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Stores a successful calculation under the owner from the validated
     * token.
     *
     * @param owner the {@code sub} of the validated bearer token, never a
     *     value from the SOAP body or header
     * @param correlationId the correlation ID from the SOAP header
     */
    public void saveDone(CalculationService.Evaluation evaluation, String owner, String correlationId) {
        jdbcTemplate.update(
                INSERT,
                evaluation.a().toString(),
                evaluation.b().toString(),
                evaluation.operator(),
                evaluation.result(),
                owner,
                "done",
                correlationId,
                null);
    }

    /**
     * Stores a business error under the owner from the validated token.
     *
     * <p>The row keeps the submitted operands, a null result and only the
     * generic business error code, never an exception message or a stack
     * trace (FR-42).</p>
     *
     * @param owner the {@code sub} of the validated bearer token, never a
     *     value from the SOAP body or header
     * @param correlationId the correlation ID from the SOAP header
     * @param errorCode the generic business error code
     */
    public void saveError(String a,
                          String b,
                          String operator,
                          String owner,
                          String correlationId,
                          String errorCode) {
        jdbcTemplate.update(
                INSERT,
                a,
                b,
                operator,
                null,
                owner,
                "error",
                correlationId,
                errorCode);
    }
}
