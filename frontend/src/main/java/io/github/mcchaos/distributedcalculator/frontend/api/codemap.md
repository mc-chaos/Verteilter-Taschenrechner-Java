# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/api/

## Responsibility
REST layer for the WebUI: HTTP endpoints, JSON payload types and translation of errors into a generic error schema.

## Design
- `CalculationController`: `@RestController` under `/api` orchestrating validation, reply-consumer arming, SOAP send, pending-result polling and reads of the stored calculations. Constructor injection of all collaborators; `ObjectProvider<Tracer>` for optional tracing.
- `ApiModels`: holder of immutable `record` DTOs (`CalculationInput`, `CorrelationResponse`, `ErrorResponse`, `ResultResponse`, `HistoryEntry`); private constructor, no instances.
- `ApiExceptionHandler`: `@RestControllerAdvice` that converts `InputException` and malformed JSON to `400`, and `DataAccessException` to `503`, never exposing internals.
- `InputException`: unchecked exception carrying a stable error `code`.

## Flow
- `POST /api/calculate`: JSON is validated, the reply consumer is armed and the SOAP request is sent. Success answers `202` with `CorrelationResponse`; a send failure disarms, drops the pending entry and answers `503`.
- `GET /api/results/{id}`: reads the pending entry. Unknown ids answer `404`, pending ones `202`, resolved ones `200` with `ResultResponse`.
- `GET /api/history`: returns the newest entries from `HistoryRepository.findLastTen`.
- Errors are caught by `ApiExceptionHandler` and rendered as `ErrorResponse`.

## Integration
- Consumes `validation`, `reply`, `soap`, `pending` and `history`.
- Called by the WebUI; returns JSON to it.
- Uses Micrometer `Tracer` to tag the current span with the correlation ID.
