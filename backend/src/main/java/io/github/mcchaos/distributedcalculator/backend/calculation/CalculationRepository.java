package io.github.mcchaos.distributedcalculator.backend.calculation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Stores every calculation in H2. */
@Repository
public class CalculationRepository {

    private final JdbcTemplate jdbcTemplate;

    public CalculationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Stores one calculation under the owner from the validated token.
     *
     * @param owner the {@code sub} of the validated bearer token, never a
     *     value from the SOAP body or header
     */
    public void save(CalculationService.Evaluation evaluation, String owner) {
        jdbcTemplate.update(
                "INSERT INTO calculation (a, b, operator, result, owner)"
                        + " VALUES (?, ?, ?, ?, ?)",
                evaluation.a().toString(),
                evaluation.b().toString(),
                evaluation.operator(),
                evaluation.result(),
                owner);
    }
}
