package io.github.mcchaos.distributedcalculator.frontend.history;

/**
 * One persisted calculation row for the history endpoint.
 */
public record HistoryRow(
        long id,
        String a,
        String b,
        String operator,
        String result,
        String status,
        String correlationId,
        String owner) {
}
