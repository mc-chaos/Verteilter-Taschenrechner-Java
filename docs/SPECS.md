# Specification — Distributed Calculator

[README](../README.md) → [docs/index.md](index.md) → **SPECS.md**

## 1. Purpose and scope

Specification for the "Distributed Calculator" demo application: a static
WebUI served by nginx that drives two Spring Boot services, an H2
database and an ActiveMQ Artemis broker to compute whole-number
arithmetic.

- **Scope:** functional and non-functional requirements, interfaces,
  data model, calculation rules, acceptance scenarios, traceability.
- **Version:** 1.0.0
- **Status:** Draft for review (concept approved, development not started)

### Goals

- Whole-number arithmetic (add, sub, mul, div) via a browser UI.
- Distributed flow: REST → SOAP → compute → H2 + Artemis → poll result.
- Last 10 calculations shown as history; manual cleanup job.
- Observability via OTLP through nginx; single entry point.

### Non-goals

- Multi-user support, authentication, authorisation.
- Floating point or decimal arithmetic.
- Remote deployment beyond local compose and CI.
- M3 per-operator microservices (only the dispatch seam is specified).

## 2. Actors and components

- **User:** single browser user, no authentication.
- **nginx:** sole entry point; serves static WebUI; proxies `/api/` and
  `/otlp/`; injects trace tag.
- **Frontend (Spring Boot):** REST API; input validation; SOAP client;
  JMS reply consumer; H2 reader.
- **Backend (Spring Boot):** SOAP endpoint `calculate`; computes; writes
  H2 and Artemis; defensive divisor guard.
- **H2 (TCP server mode):** stores every calculation.
- **ActiveMQ Artemis:** carries the current result via reply queue.
- **OTel Collector:** receives OTLP via nginx; exports to `otel-tui` and
  `otel-mcp`.

## 3. Functional requirements

| ID | Requirement | Priority | Acceptance |
|----|-------------|----------|------------|
| FR-1 | User enters two operands and an operator to calculate. | Must | Calculation submitted and result shown. |
| FR-2 | Operands are whole numbers handled as `BigInteger`. | Must | 100-digit operands computed exactly. |
| FR-3 | Zero as an operand is invalid (input validation). | Must | HTTP 400 on zero operand. |
| FR-4 | Zero as a result is allowed. | Must | `5 - 5` returns `0`. |
| FR-5 | Integer division truncates toward zero. | Must | `-7 / 2` returns `-3`. |
| FR-6 | Negative numbers are allowed as operands. | Must | `-2 + 3` returns `1`. |
| FR-7 | Operand length is limited to 100 digits. | Must | Longer input rejected with HTTP 400. |
| FR-8 | Backend keeps a defensive divisor guard that sends an error reply (same channel, correlation ID, generic code) via the reply queue. | Must | Unit test covers the guard. |
| FR-9 | Input errors return HTTP 400 with an error object; nothing is written to DB or MQ. | Must | No rows or queue messages on invalid input. |
| FR-10 | SOAP faults carry generic error codes only, no internals. | Must | No stack traces in fault. |
| FR-11 | No answer within 5 s shows "calculation not answered". | Must | Timeout message displayed. |
| FR-12 | REST call returns immediately with a correlation ID; page polls every 500 ms. | Must | Correlation ID returned; polling observed. |
| FR-13 | Frontend sends the calculation one-way over SOAP with a correlation ID in the SOAP header. | Must | One-way SOAP request contains correlation ID. |
| FR-14 | Backend computes and writes the result to H2 and Artemis. | Must | Row and queue message created. |
| FR-15 | Frontend reads the last 10 calculations from H2. | Must | History shows up to 10 rows. |
| FR-16 | Frontend reads the current result from the Artemis reply queue (JMS request-reply). | Must | Result delivered to polling client. |
| FR-17 | Shared reply queue with a JMS selector on the correlation ID; 4 s JMS timeout. | Must | Concurrent requests isolated by selector. |
| FR-18 | History displays `ORDER BY id DESC LIMIT 10`. | Must | Newest first, max 10. |
| FR-19 | Manual CLI cleanup job keeps only the last 10 entries (dry-run default, `--apply`). | Must | Dry-run prints count; apply asks confirmation. |
| FR-20 | WebUI language defaults to English with a DE/EN toggle stored in `localStorage`. | Must | Toggle persists across reload. |
| FR-21 | Display is horizontally split: TOP input and current result, BOTTOM history. | Must | Top and bottom sections present in DOM. |
| FR-22 | Single user; no authentication. | Must | No login required. |
| FR-23 | WebUI is static HTML + vanilla JS served by nginx. | Must | Static assets served by nginx. |
| FR-24 | nginx is the only entry point; `/api/` and `/otlp/` are proxied. | Must | No other service port published. |
| FR-25 | Collector exports to `otel-tui` and `otel-mcp`; no collector port published to host. | Must | OTLP only via nginx. |
| FR-26 | nginx injects a server-generated, hex-only, attribute-escaped trace tag into the initial HTML (cache disabled). | Must | Tag present, escaped. |
| FR-27 | Page ships CSP `default-src 'self'; script-src 'self'; connect-src 'self'`. | Must | CSP header present. |
| FR-28 | Reply-consumer lifecycle: frontend creates the consumer before the SOAP send, arms it before send, removes it after success or timeout, and marks the stored result `timeout` on 4 s expiry. | Must | Consumer lifecycle observable in tests. |
| FR-29 | Late replies: reply messages carry a 4 s TTL (equal to the consumer lifetime); a reply arriving within 4 s is processed, a later one expires by TTL and the client sees the timeout; undeliverable replies go to the DLQ. | Must | Expired reply discarded; DLQ receives undeliverable. |
| FR-30 | Unknown or already cleaned-up correlation ID returns HTTP 404. | Must | 404 on unknown or cleaned-up ID. |
| FR-31 | Order of expiry: at 4 s the consumer times out and the entry gets status `timeout`; a periodic sweep removes resolved entries only after a 60 s grace period. `GET` returns 200 with `timeout` for 60 s, then 404. | Must | Order verified by tests. |
| FR-32 | Correlation ID is a UUID generated by the frontend. | Must | UUID format validated. |
| FR-33 | H2 schema is initialised on startup. | Must | Tables present after boot. |
| FR-34 | Over-long operands are rejected by input validation (frontend, HTTP 400); the backend does not validate length. | Must | HTTP 400 on over-long operand. |
| FR-35 | Cleanup job edge cases: fewer than 10 rows leaves all rows; concurrent runs are serialised. | Must | Both edge cases covered by tests. |
| FR-36 | Translated UI texts for DE and EN for all user-facing messages. | Must | All messages present in both languages. |
| FR-37 | Dispatch seam: `Calculator` interface with an operator-to-implementation map; allow-listed operators and destinations; no user input interpolated into routing. | Must | Routing test with allow-list. |
| FR-38 | REST errors use schema `{code, message}`; operator set is {add, sub, mul, div}; operands are digits with optional leading minus; errors are generic (no stack traces or internal paths). | Must | Error schema validated. |
| FR-39 | Complete error path: invalid input returns 400 with no writes; the backend sends an error reply message (same correlation ID, error flag, generic code) to the reply queue, which the frontend exposes as `status: error` with a generic code; the defensive divisor guard uses the same error-reply channel; Artemis or H2 outage returns a generic 503. No HTTP 502 and no SOAP fault is used for business errors. SOAP faults occur only for protocol-level errors before message acceptance. | Must | Each path exercised by tests. |

## 4. Interfaces

### REST (via nginx `/api/`)

- `POST /api/calculate` — body `{"a":str,"b":str,"operator":str}`.
  Returns `202 {"correlationId":str}` (UUID). `400` on input error
  with error object `{"code":str,"message":str}`.
- `GET /api/results/{correlationId}` — returns `202` while pending;
  `200` with `{"status":"done|error|timeout","result":str|null,"error":obj|null}`
  once resolved; `404` for an unknown or already cleaned-up ID.
  Polling endpoint.
- `GET /api/history` — returns list of the last 10 calculations
  `{id,a,b,operator,result}`.

Error schema: `{"code":str,"message":str}`. Operator set:
`add`, `sub`, `mul`, `div`. Operands: digits with optional leading
minus. Errors are generic: no stack traces, no internal paths.

### SOAP (hand-maintained WSDL, Spring WS 5.1.0)

One-way contract (D2): the SOAP call carries input only; the result is
delivered exclusively through the JMS reply queue. There is no SOAP
response element.

- Operation `calculate(a, b, operator)` (one-way).
- Request elements: `a`, `b`, `operator`.
- Correlation ID carried as an element in the SOAP header.
- SOAP faults occur only for protocol-level errors before the message
  is accepted; the result is never returned via SOAP.
- On a calculation error the backend sends an error reply message
  (same correlation ID, error flag, generic code) to the reply queue.

### JMS (ActiveMQ Artemis)

- Reply queue: `calculator.results` (shared, selected by correlation ID).
- Dead-letter queue: `calculator.results.dlq`.
- Correlation ID set as the JMS correlation property; consumer uses a
  selector on it.
- Reply consumer armed before send; removed after success or timeout.
- JMS timeout 4 s.
- Reply messages carry a 4 s TTL (equal to the consumer lifetime): a
  reply arriving within 4 s is processed; a later one expires by TTL
  and the client sees the timeout.
- On calculation error the backend sends an error reply message (same
  correlation ID, error flag, generic code) to the reply queue.
- Undeliverable replies go to the DLQ.

## 5. Data model

Table `CALCULATION` (H2):

| Column | Type | Notes |
|--------|------|-------|
| `id` | `BIGINT` | PK, auto-increment |
| `a` | `VARCHAR(255)` | first operand |
| `b` | `VARCHAR(255)` | second operand |
| `operator` | `VARCHAR(8)` | add, sub, mul, div |
| `result` | `VARCHAR(255)` | computed result |
| `created_at` | `TIMESTAMP` | row creation time |

Index on `id` descending for history queries. Every calculation stored.
Schema initialised on startup.

## 6. Calculation rules

- Two operands and an operator: add, sub, mul, div.
- Whole numbers only; `BigInteger`.
- Zero as operand is invalid (input validation).
- Zero as result is allowed.
- Integer division truncates toward zero.
- Negative numbers allowed.
- Operand length limited to 100 digits.
- Backend keeps a defensive divisor guard (error reply via reply queue
  with a generic code, unit-tested only).

## 7. Non-functional requirements

| ID | Requirement | Category | Target |
|----|-------------|----------|--------|
| NFR-1 | Java 25 (latest LTS). | Stack | Java 25 |
| NFR-2 | Maven wrapper build. | Stack | mvnw |
| NFR-3 | Spring Boot 4.2.0. | Stack | 4.2.0 |
| NFR-4 | Spring Web Services 5.1.0, hand-maintained WSDL. | Stack | 5.1.0 |
| NFR-5 | ActiveMQ Artemis 2.57.0. | Stack | 2.57.0 |
| NFR-6 | H2 2.5.252. | Stack | 2.5.252 |
| NFR-7 | Containers via `podman compose`; Java services on `scratch` with `jlink`. | Container | pinned |
| NFR-8 | Unit tests JUnit 5 + AssertJ. | Test | JUnit 5 |
| NFR-9 | E2E via Robot Framework (Browser Library/Playwright + RESTinstance). | Test | Robot |
| NFR-10 | CI via GitHub Actions. | CI | green |
| NFR-11 | Unit, integration, E2E and observability tests. | Test | all |
| NFR-12 | Runs locally and in CI. | Deploy | both |
| NFR-13 | groupId `io.github.mcchaos`, artifactId `distributed-calculator`, package `io.github.mcchaos.distributedcalculator`. | Build | fixed |
| NFR-14 | nginx is the only entry point. | Security | single port |
| NFR-15 | CSP `default-src 'self'; script-src 'self'; connect-src 'self'`. | Security | present |
| NFR-16 | Credentials for H2 and Artemis (own, non-default). | Security | configured |
| NFR-17 | Operand length bound (100 digits) for CPU/memory. | Performance | 100 digits |
| NFR-18 | Single user; multi-user out of scope. | Scope | single |
| NFR-19 | Version source is the `VERSION` file. | Versioning | VERSION |
| NFR-20 | Observability: OTLP via nginx; trace tag injection; collector exports. | Observability | as specified |
| NFR-21 | Tools installed project-locally; no global installs. | Tooling | local only |
| NFR-22 | Milestone workflow M0-M3; GitHub upload after each milestone via merged PRs. | Process | M0-M3 |
| NFR-23 | Development starts only after human approval of the concept. | Process | approved |
| NFR-24 | Credentials for H2/Artemis come from env vars or untracked local config; no committed defaults or passwords. | Security | env only |
| NFR-25 | Container hardening: non-root, read-only root filesystem, dropped capabilities. | Container | hardened |
| NFR-26 | Reply queue backlog bounded by 4 s TTL and a max of 1000 messages or 10 MB; when the bound is reached new publishes fail with a generic error. DB growth depends on the manual cleanup job. | Performance | 1000 msg / 10 MB |

## 8. Acceptance scenarios

- **Given** valid operands `2` and `3` with operator `add`, **when** the
  user submits, **then** the result `5` is shown and a history row is
  created.
- **Given** operands `-7` and `2` with operator `div`, **when**
  computed, **then** the result is `-3` (truncation toward zero).
- **Given** operands `-2` and `3` with operator `add`, **when**
  computed, **then** the result is `1`.
- **Given** an operand `0`, **when** submitted, **then** HTTP 400 with a
  message and nothing written to DB or MQ.
- **Given** non-numeric input, **when** submitted, **then** HTTP 400 with
  a message.
- **Given** more than 10 calculations, **when** history is shown,
  **then** only the last 10 appear, newest first.
- **Given** the language toggle, **when** switched to DE and reloaded,
  **then** DE is shown (persisted in `localStorage`).
- **Given** an expired reply, **when** the JMS TTL elapses, **then** the
  reply is discarded and the client shows "calculation not answered".
- **Given** an undeliverable reply, **when** delivery fails, **then** the
  message lands in the DLQ.

## 9. Traceability

Mapping of the 25 acceptance criteria from `docs/concept.md` section 2 to
requirement IDs. Requirements with no corresponding criterion are listed
after the table.

| Criterion | Requirement IDs |
|-----------|-----------------|
| 1 | FR-1, FR-2, FR-3, FR-4, FR-5, FR-6 |
| 2 | FR-11, FR-12, FR-13, FR-14, FR-15, FR-16, FR-21, FR-28, FR-29, FR-31 |
| 3 | FR-23 |
| 4 | NFR-1 |
| 5 | NFR-2 |
| 6 | NFR-2, NFR-21 |
| 7 | NFR-8, NFR-9, NFR-11 |
| 8 | NFR-10, NFR-12 |
| 9 | NFR-13 |
| 10 | FR-23, NFR-3 |
| 11 | NFR-5, NFR-6 |
| 12 | NFR-7, NFR-25 |
| 13 | NFR-22 |
| 14 | FR-21 |
| 15 | FR-24, FR-26 |
| 16 | FR-24, NFR-14 |
| 17 | FR-25, NFR-20 |
| 18 | NFR-4 |
| 19 | FR-13, FR-16, FR-17, FR-28, FR-31, FR-32 |
| 20 | FR-2, FR-3, FR-4, FR-5, FR-6, FR-7, FR-8, FR-9, FR-34, NFR-17 |
| 21 | FR-22, NFR-18 |
| 22 | NFR-19 |
| 23 | FR-20, FR-36 |
| 24 | FR-18, FR-19, FR-35 |
| 25 | NFR-23 |

### Requirements not tied to an acceptance criterion

- FR-10: generic SOAP fault contents; criterion 18 covers SOAP/WSDL, not fault content.
- FR-27: page CSP — hardening, no criterion in concept.md section 2 covers it.
- FR-33: H2 schema initialisation on startup; criterion 11 names H2, not schema initialisation.
- FR-37: dispatch seam; no criterion covers it (criterion 13 only names the M3 routing milestone in passing).
- FR-38: REST error schema `{code, message}`; no criterion covers the error response schema.
- FR-39: complete error path (error replies, generic 503); no criterion covers error behaviour.
- NFR-15: CSP security hardening; no criterion in concept.md section 2 covers it.
- NFR-16: own, non-default H2/Artemis credentials; criterion 11 names the products, not credentials.
- NFR-24: credentials from env vars or untracked config; no criterion covers credential sourcing.
- NFR-26: bounded reply-queue backlog (1000 messages / 10 MB); no criterion sets a queue bound.

## 10. Open points

- Exact REST polling path and JSON field names to be finalised in M1.
- Queue names subject to Artemis naming constraints (M1).
- `scratch` + `jlink` feasibility validated by M0 spike (owner `warden`).
- Multi-user preconditions (per-client reply queues, TTLs) deferred.

## 11. References

- [docs/index.md](index.md) — documentation index
- [docs/concept.md](concept.md) — approved concept
- [docs/architecture.md](architecture.md) — architecture

## 12. Change history

| Date | Version | Change | Author |
|------|---------|--------|--------|
| 2026-12-11 | 0.1.0 | Initial specification | Documenter |
