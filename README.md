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
on `calculator.results` (4 s TTL); the frontend has no product
functionality yet. The concept, specification, architecture records and
product decisions remain as documentation and references; they are
authoritative for the upcoming work and do not indicate that the removed
implementation is currently available.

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
