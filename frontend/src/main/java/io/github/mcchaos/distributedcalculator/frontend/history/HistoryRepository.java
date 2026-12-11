package io.github.mcchaos.distributedcalculator.frontend.history;

import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels.HistoryEntry;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Reads the newest calculations from H2. */
@Repository
public class HistoryRepository {

    private final JdbcTemplate jdbcTemplate;

    public HistoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<HistoryEntry> findLastTen() {
        return jdbcTemplate.query(
                "SELECT id, a, b, operator, result FROM calculation ORDER BY id DESC LIMIT 10",
                (row, index) -> new HistoryEntry(
                        row.getLong("id"),
                        row.getString("a"),
                        row.getString("b"),
                        row.getString("operator"),
                        row.getString("result")));
    }
}
