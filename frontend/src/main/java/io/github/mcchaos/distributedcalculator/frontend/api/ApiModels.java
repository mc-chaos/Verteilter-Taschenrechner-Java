package io.github.mcchaos.distributedcalculator.frontend.api;

/** JSON payloads of the frontend REST API. */
public final class ApiModels {

    private ApiModels() {
    }

    /** Calculation input from the WebUI. */
    public record CalculationInput(String a, String b, String operator) {
    }

    /** Returned by {@code POST /api/calculate}. */
    public record CorrelationResponse(String correlationId) {
    }

    /** Generic REST error, never carrying internals. */
    public record ErrorResponse(String code, String message) {
    }

    /** Polling answer for {@code GET /api/results/{correlationId}}. */
    public record ResultResponse(String status, String result, String errorCode) {
    }

    /** One row of the stored calculation list (FR-44). */
    public record HistoryEntry(long id, String a, String b, String operator,
                               String result, String status, String correlationId,
                               String owner) {
    }
}
