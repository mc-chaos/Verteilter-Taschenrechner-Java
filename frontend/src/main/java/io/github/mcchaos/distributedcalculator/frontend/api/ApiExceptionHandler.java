package io.github.mcchaos.distributedcalculator.frontend.api;

import io.github.mcchaos.distributedcalculator.frontend.api.ApiModels.ErrorResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps errors to the generic REST error schema, never exposing internals. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InputException.class)
    public ResponseEntity<ErrorResponse> input(InputException error) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(error.code(), error.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> malformed() {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("INVALID_REQUEST", "Request body must be valid JSON"));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> storage() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse("SERVICE_UNAVAILABLE", "Storage unavailable"));
    }
}
