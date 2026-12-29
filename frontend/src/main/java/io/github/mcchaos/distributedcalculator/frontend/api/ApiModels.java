package io.github.mcchaos.distributedcalculator.frontend.api;

/**
 * Response models for the REST API.
 */
public final class ApiModels {

    private ApiModels() {
    }

    public record ErrorResponse(String code, String message) {
    }

    public record CalculateResponse(String correlationId) {
    }

    public record PendingResponse(String status) {
    }

    public record ResultResponse(String status, String result, String errorCode) {
    }
}
