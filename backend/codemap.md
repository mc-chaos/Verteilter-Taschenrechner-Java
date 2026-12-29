# backend/ - Spring Boot backend

Maven module `backend` (artifactId `backend`) for the backend service of the
Distributed Calculator. In Restart v2 it implements the TASK-156.3.2 walking
skeleton: a one-way SOAP endpoint at `/ws`, whole-number calculation rules,
H2 persistence, Artemis reply publish, W3C trace propagation and the
status-only actuator health endpoint on the internal management port.

## Contents

- `pom.xml` - module POM with dependencies on `contract`, Spring Web,
  Actuator, Spring Web Services, JDBC, Artemis and OpenTelemetry, H2 at
  runtime, and the Spring Boot test starter plus `artemis-jakarta-server`
  for tests.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/BackendApplication.java`
  Spring Boot application entry point.
- `src/main/resources/application.yml` - application port 8082, management
  port 9082, only `health` exposed with `show-details: never` and
  `show-components: never`, JMS health disabled; H2 datasource defaults
  `jdbc:h2:mem:calculator` (`sa`, empty password) overridable via
  `BACKEND_DATASOURCE_*`; SQL init `always`; Artemis native mode on
  `tcp://localhost:61616` overridable via `ARTEMIS_*`; JMS template TTL 4 s.
- `src/main/resources/schema.sql` - H2 schema with the `calculation` table
  (`id` identity primary key, `a`, `b`, `operator`, nullable `result` and
  `error_code`, `created_at`, nullable `owner`, not-null `status`,
  not-null unique `correlation_id`, `resolved_at`) and the descending
  `id` index `idx_calculation_id_desc`.

### Package `calculation`

- `src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/CalculationService.java`
  pure `BigInteger` arithmetic for the allow-listed operators; operands
  must match `-?[0-9]+`, integer division truncates toward zero, zero
  operands return `INVALID_OPERAND`, the defensive divisor guard returns
  `DIVISION_BY_ZERO`; no operand length limit.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/calculation/CalculationRepository.java`
  inserts one `calculation` row through `JdbcTemplate` with status `done`
  or `error`, `owner` null, `created_at` and `resolved_at` set to now.

### Package `reply`

- `src/main/java/io/github/mcchaos/distributedcalculator/backend/reply/ReplyPublisher.java`
  publishes the `calculationResponse` XML as a JMS `TextMessage` to
  `calculator.results` with `JMSCorrelationID` set to the correlation ID
  and the boolean property `error`; result or error code is XML-escaped.

### Package `ws`

- `src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/CalculationEndpoint.java`
  `@Endpoint` for `calculationRequest`: requires a non-blank SOAP header
  `correlationId`, reads optional `traceparent`/`tracestate`, continues the
  incoming W3C trace in a server span, computes, persists before publishing
  the error or result reply and ends the span.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/WebServiceConfig.java`
  `@EnableWs` configuration registering the dispatcher servlet at `/ws/*`,
  a 1 MB `SaajSoapMessageFactory`, and the WSDL bean `calculator` from
  `ws/calculator.wsdl`.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/OneWayMessageDispatcherServlet.java`
  maps the Spring WS one-way default HTTP 202 to HTTP 200.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/GenericFaultResolver.java`
  maps `ProtocolException` to a generic client fault `Invalid request` and
  any other endpoint exception to a generic server fault `Internal error`,
  without internals.
- `src/main/java/io/github/mcchaos/distributedcalculator/backend/ws/ProtocolException.java`
  protocol-level error before message acceptance.

### Tests

- `src/test/java/io/github/mcchaos/distributedcalculator/backend/ActuatorHealthTest.java`
  checks status-only health on the management port and that actuator and
  health endpoints are not exposed on the application port.
- `src/test/java/io/github/mcchaos/distributedcalculator/backend/SoapCalculationIntegrationTest.java`
  end-to-end SOAP, H2 schema, unique correlation ID, done/error rows,
  reply queue with 4 s TTL and generic client/server faults without writes.
- `src/test/java/io/github/mcchaos/distributedcalculator/backend/TracePropagationIntegrationTest.java`
  checks incoming trace continuation in the `calculate` span and reply
  publication inside that span.
- `src/test/java/io/github/mcchaos/distributedcalculator/backend/calculation/CalculationServiceTest.java`
  tests operators, truncation, negative and zero operands, generic error
  codes and large operands.
- `src/test/java/io/github/mcchaos/distributedcalculator/backend/reply/ReplyPublisherTest.java`
  tests the XML text message, correlation ID, error flag and generic codes.
- `src/test/java/io/github/mcchaos/distributedcalculator/backend/ws/WebServiceConfigMessageFactoryTest.java`
  tests the 1 MB size limit, DOCTYPE/external entity rejection, XInclude
  and a small-message control.

## Boundaries

No REST interface, no authentication and no owner binding from a token
`sub` yet (`owner` stays null; M4 follows). Persistence happens before
reply publication so a failed insert never publishes. SOAP faults are
generic client or server faults without internals; business errors travel
as error replies over the reply queue. The backend does not enforce an
operand length limit (FR-34); operator dispatch and frontend are later
tasks.
