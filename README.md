# Distributed Calculator

Distributed Calculator is a local demo: a browser UI served by nginx drives a
Spring Boot frontend (REST plus async one-way SOAP) and a Spring Boot backend
that computes whole-number arithmetic. Results are stored in H2 and the current
result is delivered over ActiveMQ Artemis; observability uses OTLP through
nginx. Single user, no authentication.

## Features

- Whole-number arithmetic: add, sub, mul, div (BigInteger).
- Operand length limited to 100 digits; zero is not a valid operand.
- Integer division truncates toward zero; negative operands allowed.
- Last 10 calculations shown as history; manual CLI cleanup job.
- DE/EN UI toggle persisted in `localStorage`.
- Horizontally split UI: top input and current result, bottom history.

## Architecture

```text
browser -> nginx (:8080) -> frontend -> (SOAP via Artemis) -> backend (router) -> operator-{add,sub,mul,div} (HTTP/JSON, 1 s timeout)
backend -> H2
```

Dispatch: `CALCULATOR_DISPATCH=remote|local` (default `local`). Operator
services are stateless; only the backend writes to H2.

| Path | Purpose |
|------|---------|
| `contract/` | Shared SOAP contract (WSDL/JAXB) |
| `backend/` | Spring Boot SOAP service, router, H2/Artemis writes |
| `backend/operator-service/` | Stateless per-operator microservice (add/sub/mul/div) |
| `frontend/` | Spring Boot REST API, validation, SOAP client, reads |
| `services/webui/` | Static HTML + JS served by nginx |
| `services/db/` | H2 container image |
| `config/` | nginx and OTel Collector configuration |
| `tests/` | Unit, integration and E2E tests |
| `docs/` | Documentation |
| `backlog/` | Task management (backlog.md) |

## Tech stack

| Area | Technology | Version |
|------|------------|---------|
| Language | Java | 25 (LTS) |
| Build | Maven Wrapper | (parent 4.2.0) |
| Framework | Spring Boot | 4.2.0 |
| Web services | Spring Web Services | 5.1.0 |
| Message broker | ActiveMQ Artemis | 2.57.0 (image 2.44.0) |
| Database | H2 | 2.5.252 |
| Containers | podman + podman compose | 6.2.1 |
| Collector | OpenTelemetry Collector | 0.167.0 |
| Unit tests | JUnit 5 + AssertJ | 5 |
| E2E tests | Robot Framework + Browser Library + RESTinstance | latest |

## Getting started

Prerequisites: JDK 25, podman with `podman compose`, and the Maven wrapper
(included). Robot E2E tests additionally need Python with a virtual
environment.

Set the credentials (no committed defaults or passwords):

```bash
export H2_USER=...          # defaults to "sa" in compose
export H2_PASSWORD=...
export ARTEMIS_USER=...
export ARTEMIS_PASSWORD=...
```

Start the stack:

```bash
./scripts/compose-up.sh
```

Open `http://localhost:8080`.

## Demo

Start the stack, then run the end-to-end smoke script against the WebUI:

```bash
export H2_PASSWORD=... ARTEMIS_USER=... ARTEMIS_PASSWORD=...
./scripts/compose-up.sh
# in another shell:
bash scripts/demo.sh
```

`scripts/demo.sh` posts a series of calculations (add, sub, mul, div,
negatives, truncation, a 40-digit operand, zero result) and error cases
(zero operand, division by zero, non-numeric, over-limit), polls each
result, and asserts the stored list (`count <= 10`, all results from this
run present). The count depends on prior runs, so it is not a fixed 10.
Example (shortened):

```text
=== add: 2 + 3 ===
Request: {"a":"2","b":"3","operator":"add"}
  correlationId=b774...6b09
  polled: status=done result=5 errorCode=
  -> PASS: add result 5
...
=== error: zero operand ===
  POST HTTP 400 code=INVALID_OPERAND
  -> PASS: zero operand 400 INVALID_OPERAND
...
list count: 10; expected present: True; success this run: 8
DEMO: all checks passed
```

## API overview

- `POST /api/calculate` — body `{"a","b","operator"}`; `202` with
  `{"correlationId"}`; `400` on input error.
- `GET /api/results/{correlationId}` — `202` while pending; `200` with
  `{"status","result","error"}` once resolved; `404` for unknown or
  cleaned-up ID.
- `GET /api/history` — last 10 calculations `{id,a,b,operator,result}`.
- `GET /actuator/health` — Spring Boot Actuator health endpoint on every
  service (backend, frontend, operator-service); returns `{"status":"UP"}`.
  Only `health` and `info` are exposed; the hand-written `/health`
  controllers remain. The OTel Collector does not query it; it only
  receives OTLP.
## Manual cleanup

The frontend jar ships a cleanup job that keeps the newest 10 calculation rows
in H2:

```bash
java -jar frontend.jar cleanup          # dry run: prints how many rows would be deleted
java -jar frontend.jar cleanup --apply  # delete after interactive confirmation
```

The H2 connection uses `H2_URL`, `H2_USER` and `H2_PASSWORD` (default URL
`jdbc:h2:tcp://h2:9092/./data/calculator`).

## Testing

```bash
./mvnw clean verify
```

Robot Framework E2E tests live under `tests/e2e` and run against a fresh
compose stack using a Python virtual environment; see
[docs/testing.md](docs/testing.md) and
[docs/robotframework-atdd.md](docs/robotframework-atdd.md).

## Documentation and contributing

- Documentation index: [docs/index.md](docs/index.md)
- Project rules: [AGENTS.md](AGENTS.md)
- Task management: [backlog/](backlog/) (backlog.md)
- Repository: https://github.com/mc-chaos/Verteilter-Taschenrechner-Java

All changes go through a feature branch and a pull request against `main`.
