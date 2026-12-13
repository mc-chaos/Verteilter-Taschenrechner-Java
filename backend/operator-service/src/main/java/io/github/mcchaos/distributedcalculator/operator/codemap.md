# backend/operator-service/src/main/java/io/github/mcchaos/distributedcalculator/operator/
## Responsibility
Application code of the operator service: bootstrap, configuration, arithmetic logic, HTTP adapter and business exception.
## Design
Layered Spring Boot: `OperatorApplication` (entry point), `OperatorConfig` (bean wiring from properties), `OperatorCalculator` (domain logic with an allow-list operator map, bound to one operator), `OperatorController` (REST adapter), `OperatorException` (typed business error carrying a code).
## Flow
In: HTTP JSON request - `OperatorController` -> `OperatorCalculator.calculate` validates operands and applies the single allowed operation - out: `CalculationResponse` with result, or 400 with `UNKNOWN_OPERATOR` / `INVALID_OPERAND` / `DIVISION_BY_ZERO` / `OPERAND_TOO_LONG`.
## Integration
Consumed by the backend's remote calculation path; depends on the `contract` module and Spring Web/Actuator.
