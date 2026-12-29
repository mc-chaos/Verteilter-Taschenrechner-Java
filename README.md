# Distributed Calculator

Distributed Calculator is a browser-based demonstration of distributed
whole-number arithmetic. Its documented target design connects a WebUI and
services through REST, SOAP and messaging, stores calculation history, and
supports observability. See the [approved concept](docs/concept.md) and
[product specification](docs/SPECS.md) for the target behavior.

## Status: Restart v2

On 2026-12-28, at the human's direction in Workroot TASK-2, all previous
calculator software artifacts were removed. Development restarted from
the existing documentation under M7 / epic TASK-156 with the initial
Maven scaffold: the modules `contract`, `backend` and `frontend`, each
Spring Boot application with a status-only health endpoint on its
internal management port. The backend walking-skeleton slice
(TASK-156.3.2) adds a one-way SOAP `calculate` endpoint at `/ws`,
`BigInteger` calculation, an H2 `calculation` table and an Artemis reply
on `calculator.results` (4 s TTL). The frontend walking-skeleton slice
(TASK-156.3.3) adds the REST endpoints, the SOAP client and the JMS
reply consumer; authentication (M4), the WebUI and the compose stack are
not part of these slices yet. The concept, specification, architecture
records and product decisions remain as documentation and references;
they are authoritative for the upcoming work and do not indicate that
the removed implementation is currently available.

Work is tracked Backlog-First. Each task uses its own feature branch and
worktree; behavior changes start with a specification, followed by contract,
tests and implementation. Changes pass the project gates and CI and reach
`main` through a pull request.

## Backend walking skeleton

The backend starts on port 8082 (management port 9082) and accepts the
one-way SOAP operation `calculate` at `POST /ws`. It uses an H2 database
and an Artemis broker, configured through environment variables:

- `BACKEND_DATASOURCE_URL` (default in-memory
  `jdbc:h2:mem:calculator;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`),
  `BACKEND_DATASOURCE_USERNAME` (default `sa`) and
  `BACKEND_DATASOURCE_PASSWORD` (default empty).
- `ARTEMIS_MODE` (default `native`), `ARTEMIS_BROKER_URL` (default
  `tcp://localhost:61616`), `ARTEMIS_USER` and `ARTEMIS_PASSWORD` (both
  default empty).

The schema is created from `backend/src/main/resources/schema.sql` on
startup and the reply is published to `calculator.results` with a 4 s
TTL.

## Frontend walking skeleton

The frontend starts on port 8080 (management port 9080) and exposes
three REST endpoints without authentication or owner checks (M4 is a
later slice):

- `POST /api/calculate` accepts `{"a":"2","b":"3","operator":"add"}` and
  answers `202 {"correlationId":"<uuid>"}`. Invalid input (malformed
  JSON, missing or non-textual fields, unknown operator, non-digit or
  zero operand, more than 100 digits) answers `400` with a generic
  `{"code":"...","message":"..."}` body and writes nothing.
- `GET /api/results/{correlationId}` answers `202` with
  `{"status":"pending"}` while the calculation is in flight and `200`
  with `{"status":"done|error|timeout","result":"...|null",`
  `"errorCode":"...|null"}` once resolved. An unknown ID and a stored
  `timeout` entry older than the 60 s grace period answer `404`.
- `GET /api/history` answers `200` with the newest 10 rows as JSON
  array entries `{id,a,b,operator,result,status,correlationId,owner}`.
  `owner` is `null` until M4 authentication.

The frontend reads and writes the `calculation` table and consumes the
Artemis reply queue. It is configured through environment variables:

- `BACKEND_WS_URL` (default `http://localhost:8082`), base URI for the
  SOAP call to `/ws`.
- `FRONTEND_DATASOURCE_URL` (default in-memory
  `jdbc:h2:mem:frontend;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`),
  `FRONTEND_DATASOURCE_USERNAME` (default `sa`) and
  `FRONTEND_DATASOURCE_PASSWORD` (default empty).
- `ARTEMIS_MODE` (default `native`), `ARTEMIS_BROKER_URL` (default
  `tcp://localhost:61616`), `ARTEMIS_USER` and `ARTEMIS_PASSWORD` (both
  default empty).
- `CALCULATOR_REPLY_TIMEOUT` (default `4s`, property
  `calculator.reply-timeout`).

A reply that does not arrive within the reply timeout is persisted as a
`timeout` row with the generic code `TIMEOUT`; late replies are ignored.
The frontend does not create the schema in production
(`spring.sql.init.mode: never`); `frontend/src/test/resources/schema.sql`
is a test copy only. The WebUI and the compose stack follow in later
slices.

## Project documentation

- [Documentation index](docs/index.md)
- [Project overview](docs/PROJECT.md)
- [Product specification](docs/SPECS.md)
- [Approved concept](docs/concept.md)
- [Workflow](docs/workflow.md)
- [Architecture decision records](docs/adr/README.md)
- [Product decision records](docs/pdr/README.md)
- [Project rules](AGENTS.md)
- [Backlog](backlog/)
- Repository: <https://github.com/mc-chaos/Verteilter-Taschenrechner-Java>
