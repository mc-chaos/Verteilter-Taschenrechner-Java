# backend/operator-service/
## Responsibility
Standalone Spring Boot microservice that performs exactly one arithmetic operator per instance, exposed as a JSON REST endpoint.
## Design
Single `@SpringBootApplication` with a configuration class that binds one `OperatorCalculator` bean from the `calculator.operator` property; a REST controller maps it to HTTP.
## Flow
In: `POST /calculate` JSON `CalculationRequest` - `OperatorController` -> `OperatorCalculator.calculate` - out: JSON `CalculationResponse` (result or error code).
## Integration
Depends on the shared `contract` module for request/response types; it is called over HTTP by the backend's `RemoteCalculator` when the backend runs in remote dispatch mode.
