# Concept — Distributed Calculator

**Status:** Approved by the human on 2026-12-11.
**Date:** 2026-12-11
**Task:** TASK-1 (M0: Concept as document)
**Source:** Interview with the human

## 1. Purpose

Demo application "Distributed Calculator": a browser UI, two Spring Boot
services, a database and a message queue, computing whole-number arithmetic
distributively.

## 2. Acceptance criteria

1. Demo app; whole numbers only; the four basic operations; 0 is not a valid
   operand.
2. Components: WebUI (HTML served by nginx) talking REST to a frontend; the
   frontend passes input ASYNC via SOAP to the backend; the backend computes,
   writes the result to a DB and to a MQ; the frontend reads the last 10
   calculations from the DB and the current result from the MQ, both returned
   to the WebUI and shown split in two.
3. WebUI (not CLI, not desktop).
4. Latest LTS = Java 25.
5. Maven.
6. Local JDK 25 and Maven already installed; no further global installs.
7. Unit tests + E2E (Robot Framework incl. Playwright) + observability-based
   testing with OTLP.
8. Runs locally and in CI (GitHub Actions).
9. groupId `io.github.mcchaos`, artifactId `distributed-calculator`, package
   `io.github.mcchaos.distributedcalculator`.
10. Spring Boot framework; WebUI = static HTML + vanilla JS served by nginx.
11. DB: H2; MQ: ActiveMQ Artemis.
12. Containers via `podman compose`; Java services from `scratch` with `jlink`.
13. Upload to GitHub after each milestone; milestones M0
    (infrastructure/tools/backlog/spec/concept), M1 (development), M2 (demo), M3
    (backend as router for microservices per operation).
14. Display horizontally split: TOP calculate + current result, BOTTOM history.
15. Observability covers WebUI and nginx: nginx reverse-proxies `/otlp/` to the
    collector and injects the trace tag into the HTML at initial load.
16. nginx is the ONLY entry point; `/api/` is proxied through nginx; frontend
    and all other services are not directly reachable.
17. Collector exports outbound to `otel-tui` (human) and `otel-mcp` (agent); no
    inbound collector port.
18. SOAP via Spring Web Services with a hand-maintained WSDL.
19. JMS request-reply with correlation ID.
20. Zero is invalid only as INPUT operand; zero as RESULT is allowed; integer
    division truncating toward zero; `BigInteger`; negative numbers allowed.
21. Single user only; multi-user is out of scope.
22. Version source: `VERSION` file.
23. WebUI language: English default, DE/EN toggle.
24. A manual CLI cleanup job keeps only the last 10 DB entries.
25. Development starts only after the human's final approval of the concept.

## 3. Architecture

Components and responsibilities:

- **nginx**: single entry point. Serves the static WebUI, proxies `/api/` to
  the frontend and `/otlp/` to the OTel Collector, injects the trace tag into
  the HTML at initial load. Only nginx publishes a port.
- **Frontend** (Spring Boot): REST endpoint for the WebUI; validates input;
  sends the calculation one-way SOAP to the backend with a correlation ID in
  the SOAP header; sets that ID as the JMS correlation ID property of the
  reply; reads the last 10 calculations from H2 and the current result from
  Artemis (JMS reply queue); returns both to the WebUI.
- **Backend** (Spring Boot): SOAP endpoint `calculate(a, b, operator)`;
  computes; writes to H2 and Artemis; validates the divisor (defense in
  depth) and answers with a generic SOAP fault if it ever sees zero; dispatch
  seam so M3 can replace the local calculation by per-operator services.
- **H2** in TCP server mode as its own compose service with its own
  credentials.
- **ActiveMQ Artemis** with its own credentials.
- **OTel Collector** receiving OTLP via nginx and exporting to `otel-tui` and
  `otel-mcp` on the host.

Data flow (sequence): browser → nginx → frontend (REST) → backend (SOAP
one-way + correlation ID) → H2 + Artemis → frontend (reply queue + history
query) → nginx → browser. Polling: the REST call returns immediately with
the correlation ID; the page polls every 500 ms for the result; the 5 s limit
is the client poll timeout and shows "calculation not answered". The reply
consumer waits 4 s, below the 5 s client poll timeout, so the UI always gets
a definite state. The MQ result and the DB history are displayed
independently; the history may lag.

Reply handling: one correlation ID per request isolates concurrent tabs and
double submits. The correlation ID travels as an element in the SOAP header
and is set as the JMS correlation ID property of the reply; the consumer
selects on it. The reply consumer is per request (or uses a JMS selector on
the correlation ID), armed before the send, removed after success or timeout.
It waits 4 s, below the 5 s client poll timeout, so the UI always gets a
definite state. A timed-out poll does not silently discard a late reply.

Dispatch seam: a `Calculator` interface with an operator-to-implementation
map, allow-listed operator names, no user input interpolated into routing.
Operators and destinations are allow-listed; user input is never interpolated
into routing.

Failure paths: a backend crash after SOAP receipt yields no reply and the
client shows the timeout message. If Artemis or H2 is down, the error is
displayed in the UI. Undeliverable replies go to a dead-letter queue.

## 4. Technology stack

| Item | Choice |
|---|---|
| Language | Java 25 (latest LTS) |
| Build | Maven wrapper |
| Framework | Spring Boot 4.2.0 |
| Web services | Spring Web Services 5.1.0 |
| Message broker | ActiveMQ Artemis 2.57.0 |
| Database | H2 2.5.252 |
| Containers | podman 6.2.1 + `podman compose` |
| Observability | OTel Collector, `otel-tui`, `otel-mcp` |
| Unit tests | JUnit 5 + AssertJ |
| E2E tests | Robot Framework + Browser Library (Playwright) + RESTinstance |
| CI | GitHub Actions |
| Environment | Linux, 16 CPUs, 27 GiB RAM, gh authenticated as `mc-chaos` |

## 5. Calculation rules

Whole numbers only, two operands and an operator (add, sub, mul, div). Zero as
operand is rejected at input. Zero as result is allowed. Integer division
truncates toward zero. Negative numbers allowed. `BigInteger`. Operand length
limited (proposal: 100 digits) to bound CPU and memory. Zero operands are
rejected at input, so the UI cannot trigger a zero divisor. The backend keeps
a defensive divisor guard (defense in depth); if it ever fires it answers
with a generic SOAP fault (no stack trace, no internals). The guard is
covered by a unit test only, never by an E2E test.

## 6. Error behaviour

Input errors (zero operand, non-digits, unknown operator, too long) → HTTP 400
with a message; nothing written to DB or MQ. SOAP faults carry generic error
codes only, no stack traces. No answer within 5 s → timeout message. Backend
crash after SOAP receipt → no reply → timeout message. A zero divisor reaching
the backend (only possible outside the UI) → generic SOAP fault (no stack
trace, no internals); unit-tested only. Artemis or H2 down → error displayed
in the UI. Undeliverable replies → dead-letter queue.

## 7. Data

H2 stores every calculation. Display uses `ORDER BY id DESC LIMIT 10`. Manual
CLI cleanup job keeps only the last 10 entries: dry-run by default, `--apply`
deletes. With `--apply` the job prints the affected count and requires an
interactive confirmation; dry-run stays the default.

## 8. Web UI

Static HTML + vanilla JS, English default, DE/EN toggle stored in
`localStorage`, horizontal split: top input and current result, bottom
history. One correlation ID per request isolates concurrent tabs and double
submits.

## 9. Observability

Browser SDK sends spans to `/otlp/`; nginx injects an escaped, server-generated
hex-only trace tag into the initial HTML response only (cache disabled), not
into assets; nginx proxies OTLP; collector exports to `otel-tui` and
`otel-mcp`. "No inbound collector port" means no port published to the host;
OTLP arrives via nginx. The collector publishes no port to the host; all OTLP
from the browser passes through nginx (`/otlp/`) to the collector on the
internal compose network. The trace tag is escaped for its exact context (HTML
attribute). The page ships a Content-Security-Policy, for example
`default-src 'self'; script-src 'self'; connect-src 'self'`. Observability
tests check via MCP that one calculation yields a trace with frontend and
backend spans and the correlation ID as an attribute.

## 10. Containers and network

`podman compose`; only nginx publishes a port; internal network for all
services; Java services on `scratch` with `jlink`, non-root, read-only
rootfs, dropped capabilities; infrastructure on official images with pinned
digests. The JRE-image fallback deviates from criterion 12 and is a
decision only the human can make. Spike pass/fail criteria: boots, serves
HTTP, CA certs work, timezone correct, `/tmp` writable, runs non-root. Owner:
`warden`. Deadline: within M0.

## 11. Testing

Unit (JUnit 5 + AssertJ), integration (SOAP + queue), E2E (Robot Framework
against a freshly started compose stack, checked via UI, DB and queue),
observability (OTLP via MCP), CI via GitHub Actions.

## 12. Milestones

M0-M3 as in criterion 13; M1 starts with a walking skeleton and is split into
M1.1-M1.4. M1.1 project skeleton (pom, wrapper, build green, CI skeleton).
M1.2 walking skeleton (one calculation end to end). M1.3 breadth (all
operators, error cases, history, cleanup job). M1.4 hardening (E2E,
observability tests, container hardening, docs).

## 13. Workflow and versioning

Feature branch + pull request per task; no push to `main`; GitHub upload after
each milestone via merged PRs. `VERSION` file is the single version source, CI
checks it matches `pom.xml`. Per-client reply queues and message TTLs are a
precondition for any multi-user change.

## 14. Decisions and accepted risks

- D1: `/otlp/` stays without authentication - accepted risk for a demo (PA-F1).
- D2: one reply path - SOAP one-way, result only via JMS reply queue; consumer
  armed before send; JMS timeout below the HTTP timeout (SK-F1).
- D3: zero operands are rejected at input, so the UI cannot trigger a zero
  divisor. The backend keeps a defensive divisor guard (defense in depth); if
  it ever fires it answers with a generic SOAP fault (no stack trace, no
  internals). The guard is covered by a unit test only, never by an E2E test
  (SK-F2).
- D4: `scratch` + `jlink` is validated by a spike in M0; if negative,
  documented switch to a JRE image (SK-F3).
- D5: dispatch seam now for M3, avoiding later rework (SK-F4).
- Adopted without further decision: hex-only trace tag (PA-F2); own
  credentials for H2 (PA-F3) and Artemis (PA-F4); operand length limit
  (PA-F5); generic SOAP faults (PA-F6); container hardening (PA-F7); pinned
  versions and digests (PA-F8); M1 sub-milestones (SK-F16); `pyproject.toml`
  removed in M0 so `VERSION` is first version source (SK-F13).
- D3 contradiction reconciled: the UI cannot trigger a zero divisor; the
  backend keeps a defensive guard answering a generic SOAP fault, unit-tested
  only (SK-F10).
- Finding IDs renumbered so each appears exactly once (SK-F11).
- Unique finding IDs per report (SK-*, PA-*) are used everywhere; no ID is
  reused (SK-F15).
- Criterion 17 confirmed: the collector publishes no port to the host; OTLP
  reaches it only via nginx on the internal compose network (SK-F12).
- Client poll timeout 5 s with 500 ms interval; REST returns immediately; MQ
  result and DB history displayed independently (SK-F5).
- Reply consumer per request, armed before send, removed after success or
  timeout; late replies not silently discarded (SK-F6).
- Trace tag only in initial HTML response, cache disabled; no inbound
  collector port on host (SK-F7).
- Backend validates divisor; SOAP fault on zero; unit-tested only (SK-F8).
- Two tabs or double submits isolated by one correlation ID per request
  (SK-F9).
- Trace tag escaped for HTML attribute context; CSP shipped (PA-F9).
- Per-client reply queues and message TTLs are a precondition for multi-user
  (PA-F10).
- Cleanup `--apply` prints affected count and requires confirmation (PA-F11).
- OTLP trace flooding is out of scope for the demo (accepted risk) (PA-F16).
- Dispatch seam allow-lists operators and destinations; no user input
  interpolated into routing (PA-F13).
- JRE-image fallback deviates from criterion 12; human decides; spike owned by
  `warden`, deadline within M0 (SK-F14).
- Judge: all 25 criteria are recorded verbatim in section 2; re-judging
  happens against this document.

## 15. Open risks

`scratch`+`jlink` feasibility, H2 TCP mode as shared service, single-user
assumption, no remote yet (GitHub upload after M0). OTLP trace flooding out
of scope for the demo (accepted risk).

Disposition as of 2026-12-19:

- `scratch`+`jlink` feasibility: closed. ADR-004 is accepted after the M0
  spike (TASK-9) passed on 2026-12-11; evidence in `docs/architecture.md`
  section "jlink spike".
- H2 TCP mode as shared service: closed with the realised mitigation. H2
  runs as its own compose service (`podman-compose.yml`, service `h2`) and
  each workload has its own credentials, as ADR-001 proposed.
- Single-user assumption: closed. Multi-user operation with roles and
  per-user history since M4 (PDR-001, `docs/PROJECT.md`).
- No remote yet: closed. `origin` exists
  (`https://github.com/mc-chaos/Verteilter-Taschenrechner-Java.git`).
- OTLP trace flooding: accepted risk, unchanged (TASK-16 decision,
  PA-F16).
