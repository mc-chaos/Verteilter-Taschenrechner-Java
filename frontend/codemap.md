# frontend/ - Spring Boot frontend

Maven module `frontend` (artifactId `frontend`) for the frontend service of the
Distributed Calculator. In Restart v2 it implements the TASK-156.3.3 walking
skeleton: the REST API (`POST /api/calculate`, `GET /api/results/{id}`,
`GET /api/history`), input validation, the outbound one-way SOAP client, the
per-request JMS reply consumer, the in-memory pending store and the H2 reader
plus timeout-row writer, alongside the status-only actuator health endpoint on
the internal management port. It serves browsers over REST, calls the backend
at `/ws` over SOAP and consumes replies from Artemis.

## Contents

- `pom.xml` - module POM with dependencies on `contract`, Spring Web,
  Actuator, JDBC, Artemis, Spring Web Services (SAAJ), OpenTelemetry, H2 at
  runtime, the Spring Boot test starter and `artemis-jakarta-server` for
  tests.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/FrontendApplication.java`
  Spring Boot application entry point; enables scheduling (`@EnableScheduling`,
  used by the pending sweep) and binds `FrontendProperties`.
- `src/main/resources/application.yml` - application port 8080, management
  port 9080 with only `health` exposed, `show-details: never`,
  `show-components: never` and JMS health disabled; H2 datasource default
  `jdbc:h2:mem:frontend;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE` (`sa`,
  empty password) overridable via `FRONTEND_DATASOURCE_*`; SQL init `never`;
  Artemis native mode on `tcp://localhost:61616` overridable via
  `ARTEMIS_*`; `calculator.backend.uri` default `http://localhost:8082`
  overridable via `BACKEND_WS_URL`; `calculator.reply-timeout` default `4s`
  overridable via `CALCULATOR_REPLY_TIMEOUT`.

### Package `api`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/api/CalculationController.java`
  REST endpoints `POST /api/calculate` (validates, arms the reply consumer,
  sends SOAP with optional `traceparent`/`tracestate` headers, answers `202`
  with `{correlationId}`, generic `400` on invalid input, generic `503` on
  JMS/SOAP failure without writing) and `GET /api/results/{correlationId}`
  (in-memory snapshot first: `202` pending, `200` resolved; otherwise stored
  row; `404` for unknown ID or expired timeout row after the 60 s grace;
  `503` on H2 read failure).
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/api/HistoryController.java`
  REST endpoint `GET /api/history` returning the newest 10 stored rows as a
  JSON array (`200`), generic `503` on H2 read failure.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/api/ApiModels.java`
  response records `ErrorResponse(code, message)`, `CalculateResponse(correlationId)`,
  `PendingResponse(status)` and `ResultResponse(status, result, errorCode)`.

### Package `config`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/config/FrontendProperties.java`
  `@ConfigurationProperties(prefix = "calculator")` with `backend.uri`
  (default `http://localhost:8082`) and `replyTimeout` (default `4s`).

### Package `validation`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/validation/InputValidator.java`
  parses the JSON object body with `a`, `b`, `operator` as text fields;
  allow-listed operators from `CalculationContract.OPERATORS`; operands must
  match `-?[0-9]+`, at most 100 digits and non-zero; throws
  `InvalidRequestException` with generic codes `INVALID_REQUEST`,
  `UNKNOWN_OPERATOR`, `INVALID_OPERAND`, `OPERAND_TOO_LONG`.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/validation/InvalidRequestException.java`
  validation error carrying a generic error code and message.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/validation/ValidCalculation.java`
  record of a validated `(a, b, operator)` request.

### Package `soap`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/soap/SoapClient.java`
  builds a SOAP 1.1 envelope with SAAJ for `calculationRequest` (`a`, `b`,
  `operator`) in the contract namespace and POSTs it to
  `<backend.uri>/ws` with the `correlationId` header plus derived
  `traceparent`/`tracestate` headers. Continues an incoming W3C trace as a
  `calculate` server span (`correlationId` attribute) with a child `soap-send`
  client span. 2 s connect timeout, 5 s request timeout, requires HTTP `200`;
  failures raise `SoapClientException` without leaking internals.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/soap/SoapClientException.java`
  generic SOAP send failure.

### Package `pending`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/pending/PendingResults.java`
  in-memory `ConcurrentHashMap` store of in-flight calculations with status
  `PENDING`, `DONE`, `ERROR`, `TIMEOUT`; keeps resolved entries for the 60 s
  grace period (`GRACE`), `TIMEOUT` code constant, atomic `arm`, `complete`,
  `expire` (with optional pre-publish hook to persist the timeout row) and a
  5 s `@Scheduled` sweep.

### Package `reply`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/reply/ReplyConsumer.java`
  opens one JMS connection, session and selector consumer on
  `calculator.results` filtered by `JMSCorrelationID` per request before the
  SOAP send; waits on a daemon executor until a matching reply or the
  configured timeout; `TextMessage` replies are parsed by `ReplyXmlParser` and
  complete the pending entry. On expiry it persists a `timeout` row via
  `HistoryRepository.saveTimeout`; late or malformed replies are ignored.
  `ArmedReply.startWaiting()` starts the wait, `abort()` cancels and closes.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/reply/ReplyUnavailableException.java`
  raised when the reply consumer cannot be armed or scheduled.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/reply/ReplyXmlParser.java`
  parses the `calculationResponse` XML in the contract namespace into
  `Reply(result, errorCode)`; disables DTD, external general/parameter
  entities, XInclude and external DTD/Schema access, caps input at 1 MB and
  returns `null` for malformed or foreign content.

### Package `history`

- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/history/HistoryRepository.java`
  `JdbcTemplate` access to the `calculation` table: `findLatest()` (newest 10
  rows, descending `id`), `findByCorrelationId()`, `saveTimeout()` (insert
  `timeout` row with `error_code` `TIMEOUT`, `result`/`owner` null, or update
  an existing row for the same correlation ID in a transaction) and the 60 s
  `withinGrace` check.
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/history/HistoryRow.java`
  record for one history row (`id, a, b, operator, result, status,
  correlationId, owner`).
- `src/main/java/io/github/mcchaos/distributedcalculator/frontend/history/StoredResult.java`
  persisted result lookup (`result, status, errorCode, resolvedAt`).

### Tests

- `src/test/java/io/github/mcchaos/distributedcalculator/frontend/ActuatorHealthTest.java`
  checks status-only health on the management port and that actuator and
  health endpoints are not exposed on the application port.
- `src/test/java/io/github/mcchaos/distributedcalculator/frontend/api/CalculationApiIntegrationTest.java`
  end-to-end REST calculation flow with a fake SOAP backend and embedded
  Artemis: validation errors, `202` pending, done/error results, history and
  stored timeout grace handling.
- `.../api/CalculationTimeoutIntegrationTest.java` and
  `.../api/CalculationShortTimeoutIntegrationTest.java` cover reply timeout,
  persisted `timeout` row, late replies ignored and grace expiry.
- `.../api/CalculationTransportFailureIntegrationTest.java` covers backend
  unreachable: generic `503`, no row, pending entry removed.
- `.../api/MalformedReplyIntegrationTest.java` covers malformed/non-text
  replies, oversized XML and XXE attempts ignored without reading files.
- `src/test/java/io/github/mcchaos/distributedcalculator/frontend/reply/ReplyXmlParserTest.java`
  unit tests for valid result/error replies, malformed XML, external entities,
  DTD/XInclude and the 1 MB limit.
- `src/test/java/io/github/mcchaos/distributedcalculator/frontend/TracePropagationIntegrationTest.java`
  checks continuation of incoming `traceparent`/`tracestate` in the
  `calculate` server span and propagation to the `soap-send` client span.
- `src/test/java/io/github/mcchaos/distributedcalculator/frontend/support/`
  test helpers: `FakeSoapBackend`, `JmsProbe`, `JmsReplies`, `SoapXml`,
  `TestHttp`, `ApiAssertions`.
- `src/test/resources/schema.sql` - test copy of the backend H2 `calculation`
  schema (table and descending `id` index); loaded in tests because production
  keeps `spring.sql.init.mode: never`.

## Data flow

1. Browser/client `POST /api/calculate` -> `InputValidator` validates JSON.
2. `CalculationController` generates a UUID correlation ID, arms a
   `ReplyConsumer` on `calculator.results`, sends `calculationRequest` via
   `SoapClient` to the backend `/ws`, and answers `202 {correlationId}`.
3. Backend reply on Artemis (`JMSCorrelationID`) is parsed by `ReplyXmlParser`
   and completes the in-memory `PendingResults` entry.
4. Polling `GET /api/results/{correlationId}` reads the pending store first,
   then the stored H2 row; `GET /api/history` reads the newest 10 H2 rows.
5. On reply timeout the pending entry becomes `TIMEOUT` and a `timeout` row is
   written to H2; resolved entries are swept after the 60 s grace period.

## Boundaries

No authentication, session, owner filter or token exchange (M4 is a later
slice; `owner` stays null), no WebUI and no compose services yet. The frontend
does not create the schema in production (`spring.sql.init.mode: never`); the
H2 `calculation` table is owned by the backend and `frontend/src/test/resources/schema.sql`
is a test copy only. Error responses are generic (`{code, message}`) without
internals.
