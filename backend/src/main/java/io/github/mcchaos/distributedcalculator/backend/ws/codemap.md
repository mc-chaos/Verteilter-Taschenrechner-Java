# backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/
## Responsibility
SOAP inbound adapter of the backend: a one-way `calculate` endpoint and the Spring-WS servlet/WSDL configuration.
## Design
`CalculationEndpoint` is a Spring-WS `@Endpoint` with `@PayloadRoot`/`@RequestPayload`/`@SoapHeader` binding. It extracts the W3C `traceparent` header into an OpenTelemetry context and starts a Micrometer span (via `ObjectProvider<Tracer>`), tags the correlation ID, then delegates to `Calculator`, `CalculationRepository` and `ReplyPublisher`. `WebServiceConfig` enables Spring-WS and serves the hand-maintained WSDL.
## Flow
In: SOAP request element `calculate` plus correlation-id header - `calculate` -> trace extraction -> `handle`: `Calculator.evaluate`, `CalculationRepository.save`, `ReplyPublisher.publishResult`; on `CalculationException` -> `publishError` - out: no SOAP response, only a JMS reply message.
## Integration
Depends on `calculation` and `reply` packages, the `contract` module for namespace and element names, and the WSDL at `ws/calculator.wsdl`; invoked by the frontend.
