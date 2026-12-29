package io.github.mcchaos.distributedcalculator.backend.calculation;

import io.github.mcchaos.distributedcalculator.contract.CalculationResponse;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Writes accepted calculations to the H2 {@code calculation} table.
 */
@Repository
public class CalculationRepository {

    private final JdbcTemplate jdbcTemplate;

    public CalculationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(String a, String b, String operator, String correlationId,
            CalculationResponse response) {
        boolean error = response.getErrorCode() != null;
        Timestamp now = Timestamp.from(Instant.now());
        jdbcTemplate.update(
                "INSERT INTO calculation "
                        + "(a, b, operator, result, error_code, created_at, owner, status, "
                        + "correlation_id, resolved_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                a,
                b,
                operator,
                response.getResult(),
                response.getErrorCode(),
                now,
                null,
                error ? "error" : "done",
                correlationId,
                now);
    }
}
