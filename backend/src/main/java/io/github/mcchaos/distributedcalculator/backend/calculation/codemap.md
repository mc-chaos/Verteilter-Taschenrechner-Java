# backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/
## Responsibility
Calculation domain of the backend: input validation, arithmetic evaluation, persistence and the local/remote dispatch seam.
## Design
Strategy pattern via the `Calculator` interface with two implementations (`LocalCalculator`, `RemoteCalculator`) selected by `DispatchConfig` using `@ConditionalOnProperty`. `CalculationService` holds the allow-listed operation map and the `Evaluation` record; `CalculationRepository` uses `JdbcTemplate`; `CalculatorProperties` binds `calculator.*`; `CalculationException` carries business error codes.
## Flow
In: operand strings and an operator - `Calculator.evaluate` (local: `CalculationService.evaluate`; remote: HTTP `POST /calculate` to an allow-listed operator base URL) - out: `Evaluation` (operands, operator, result string) or `CalculationException` with a code.
## Integration
Consumed by the SOAP endpoint `ws.CalculationEndpoint`; the remote path depends on the `operator-service`; persists into H2 via JDBC; shares `CalculationRequest`/`CalculationResponse` with the `contract` module.
