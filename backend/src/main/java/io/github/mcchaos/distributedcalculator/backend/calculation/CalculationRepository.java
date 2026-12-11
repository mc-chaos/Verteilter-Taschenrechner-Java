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

    public void save(CalculationService.Evaluation evaluation) {
        jdbcTemplate.update(
                "INSERT INTO calculation (a, b, operator, result) VALUES (?, ?, ?, ?)",
                evaluation.a().toString(),
                evaluation.b().toString(),
                evaluation.operator(),
                evaluation.result());
    }
}
