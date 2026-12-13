# frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/soap/

## Responsibility
Outbound one-way SOAP client that hands a validated calculation to the backend.

## Design
- `SoapClientConfig`: `@Configuration` providing a `WebServiceTemplate` bean with a `SaajSoapMessageFactory` and the backend URI from `calculator.backend.uri`.
- `SoapCalculationClient`: Spring `@Component` building the SOAP envelope manually via SAAJ.
  - Correlation ID in the SOAP header element from `CalculationContract`.
  - `traceparent` header derived from the current Micrometer trace context (optional `ObjectProvider<Tracer>`).
  - Body with `a`, `b` and `operator` children in the contract namespace.
  - Sends through the template's first `WebServiceMessageSender` connection; errors become `IllegalStateException`.

## Flow
`ValidatedInput` + correlation ID → `send` → `createWebServiceMessage` → `write` (header + body) → `sender.createConnection(uri)` → `connection.send(message)` → check `hasError()` → return (no response expected).

## Integration
- Called by `CalculationController` after validation and before polling.
- Depends on the `contract` module, Spring Web Services/SAAJ, the backend SOAP endpoint and optional tracing.
- The reply arrives separately via `reply`.
