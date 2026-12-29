package io.github.mcchaos.distributedcalculator.frontend.history;

import java.sql.Timestamp;

/**
 * Persisted result lookup for {@code GET /api/results/{correlationId}}.
 */
public record StoredResult(
        String result,
        String status,
        String errorCode,
        Timestamp resolvedAt) {
}
