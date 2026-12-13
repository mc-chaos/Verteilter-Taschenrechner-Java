# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/validation/

## Responsibility
Validates calculation input before anything is sent to the backend or stored.

## Design
- `CalculationInputValidator`: Spring `@Component` with constants `MAX_DIGITS = 100` and an allow-listed operator set (`add`, `sub`, `mul`, `div`).
- Returns the immutable `ValidatedInput` record (`a`, `b`, `operator`), decoupling callers from the raw DTO.
- Operand rules: required, trimmed, optional leading minus, digits only, at most 100 digits, non-zero (`BigInteger.signum`).
- Violations raise `InputException` with stable codes (`INVALID_REQUEST`, `INVALID_OPERAND`, `OPERAND_TOO_LONG`, `UNKNOWN_OPERATOR`).

## Flow
`ApiModels.CalculationInput` → `validate` → `operand(a)`, `operand(b)`, operator check → `ValidatedInput` or `InputException`.

## Integration
- Consumed by `CalculationController.calculate`.
- Errors are rendered by `ApiExceptionHandler` as HTTP `400` with the generic `ErrorResponse`.
- Tested by `CalculationInputValidatorTest`.
