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
- **Status:** Milestones M1 to M3 are implemented and released as
  `1.0.0`; the M4 delta is implemented in story 34.7 (not yet released).

### Goals

- Whole-number arithmetic (add, sub, mul, div) via a browser UI.
- Distributed flow: REST → SOAP → compute → H2 + Artemis → poll result.
- Per-user history (newest 10 per user; admin union); cleanup job.
- Observability via OTLP through nginx; single entry point.

### Non-goals

- Multi-user support, authentication, authorisation —
  **removed and narrowed by M4** (FR-22, FR-40 to FR-52,
  NFR-18, NFR-27 to NFR-29; PDR-001, ADR-010 to ADR-014).
- Floating point or decimal arithmetic.
- Remote deployment beyond local compose and CI.
- M3 per-operator microservices (only the dispatch seam is specified).

## 2. Actors and components

- **Authenticated user `admin`:** admin role; sees all users' entries
  in the history view under the union rule decided in PDR-001 (no
  fixed total row count is specified here); may open other
  users' entries with status `done` or `error`, but not those
  with status `timeout` (FR-42; server-side check).
- **Authenticated users `user1`, `user2`:** user role; each sees
  only their own entries and opens only their own results.
  There are no further roles or users in M4 (PDR-001).
- **Service identities:** one OIDC client per workload, each
  with its own audience and smallest scope; a service token
  identifies a client, not a user, and carries no end-user role
  (FR-49, invariants I2 and I3).
- **Identity provider (Rauthy):** runs in compose; its login
  page is the sign-in page; the WebUI has no login form of its
  own (ADR-010, FR-46).
- **step-ca:** own container; JWK provisioner, no ACME;
  short-lived leaf certificates (about 24 h) (ADR-011, NFR-27).
- **nginx:** sole entry point and TLS terminator on port 8443;
  serves static WebUI; proxies `/api/` and `/otlp/`; injects
  trace tag; passes the `Authorization` header to the collector
  unchanged (ADR-014).
- **Frontend (Spring Boot):** REST API; input validation; SOAP
  client; JMS reply consumer; H2 reader; exchanges the user's
  token for a backend-audience token preserving `sub`
  (ADR-012, FR-50).
- **Backend (Spring Boot):** SOAP endpoint `calculate`;
  computes; writes H2 and Artemis; defensive divisor guard;
  enforces `owner = sub` server-side (FR-41, FR-42).
- **Cleanup job:** own service client without a user context;
  never appears as author in a user's history (FR-51).
- **H2 (TCP server mode):** stores every calculation with its
  owner attribution (section 5).
- **ActiveMQ Artemis:** carries the current result via reply queue.
- **OTel Collector:** receives OTLP via nginx only with a valid
  token for its own audience; exports to `otel-tui` and
  `otel-mcp` (FR-52).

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
| FR-15 | Frontend reads per-user history from H2 (see FR-18). | Must | Per-user rows shown. |
| FR-16 | Frontend reads the current result from the Artemis reply queue (JMS request-reply). | Must | Result delivered to polling client. |
| FR-17 | Shared reply queue with a JMS selector on the correlation ID; 4 s JMS timeout. | Must | Concurrent requests isolated by selector. |
| FR-18 | History: newest 10 entries per user; `admin` sees the union of all users' entries under the rule decided in PDR-001 (no fixed total row count). | Must | Newest first per user; admin view per PDR-001. |
| FR-19 | Manual CLI cleanup job (dry-run default, `--apply`) retains the newest 10 entries for `user1`/`user2` and all `admin` entries. | Must | Dry-run prints count; apply asks confirmation. |
| FR-20 | WebUI language defaults to English with a DE/EN toggle stored in `localStorage`. | Must | Toggle persists across reload. |
| FR-21 | Display is horizontally split: TOP input and current result, BOTTOM history. | Must | Top and bottom sections present in DOM. |
| FR-22 | Authenticated multi-user operation; roles `admin`/`user`. | Must | Login required; no anonymous use. |
| FR-23 | WebUI is static HTML + vanilla JS served by nginx. | Must | Static assets served by nginx. |
| FR-24 | nginx is the only entry point; `/api/` and `/otlp/` are proxied. | Must | No other service port published. |
| FR-25 | Collector exports to `otel-tui` and `otel-mcp`; no collector port published to host. | Must | OTLP only via nginx. |
| FR-26 | nginx injects a server-generated, hex-only, attribute-escaped trace tag into the initial HTML (cache disabled). | Must | Tag present, escaped. |
| FR-27 | Page ships CSP `default-src 'self'; script-src 'self'; connect-src 'self'`. | Must | CSP header present. |
| FR-28 | Reply-consumer lifecycle: frontend creates the consumer before the SOAP send, arms it before send, removes it after success or timeout, and marks the stored result `timeout` on 4 s expiry. | Must | Consumer lifecycle observable in tests. |
| FR-29 | Late replies: reply messages carry a 4 s TTL (equal to the consumer lifetime); a reply arriving within 4 s is processed, a later one expires by TTL and the client sees the timeout; undeliverable replies go to the DLQ. | Must | Expired reply discarded; DLQ receives undeliverable. |
| FR-30 | Unknown, cleaned-up or not permitted correlation ID returns HTTP 404; the response when opening an entry does not distinguish a foreign, not permitted entry from an unknown one. | Must | Uniform 404 on opening; history list visibility unaffected. |
| FR-31 | Order of expiry: at 4 s the consumer times out and the entry gets status `timeout`; a periodic sweep removes resolved entries only after a 60 s grace period. `GET` returns 200 with `timeout` for 60 s, then 404. | Must | Order verified by tests. |
| FR-32 | Correlation ID is a UUID generated by the frontend. | Must | UUID format validated. |
| FR-33 | H2 schema is initialised on startup. | Must | Tables present after boot. |
| FR-34 | Over-long operands are rejected by input validation (frontend, HTTP 400); the backend does not validate length. | Must | HTTP 400 on over-long operand. |
| FR-35 | Cleanup edge cases per retention rule: below the newest-10 cap for `user1`/`user2` nothing is deleted (`admin` entries are kept in full); concurrent runs are serialised. | Must | Both edge cases covered by tests. |
| FR-36 | Translated UI texts for DE and EN for all user-facing messages. | Must | All messages present in both languages. |
| FR-37 | Dispatch seam: `Calculator` interface with an operator-to-implementation map; allow-listed operators and destinations; no user input interpolated into routing. | Must | Routing test with allow-list. |
| FR-38 | REST errors use schema `{code, message}`; operator set is {add, sub, mul, div}; operands are digits with optional leading minus; errors are generic (no stack traces or internal paths). | Must | Error schema validated. |
| FR-39 | Complete error path: invalid input returns 400 with no writes; the backend sends an error reply message (same correlation ID, error flag, generic code) to the reply queue, which the frontend exposes as `status: error` with a generic code; the defensive divisor guard uses the same error-reply channel; Artemis or H2 outage returns a generic 503. No HTTP 502 and no SOAP fault is used for business errors. SOAP faults occur only for protocol-level errors before message acceptance. | Must | Each path exercised by tests. |
| FR-40 | Every component authenticates, service-to-service included (frontend, backend, operator services, OTLP endpoint; every `/api/` path). Interpretation (recorded by TASK-34.7.11, decided 2026-12-13): (a) the static WebUI shell served by nginx is unauthenticated because it contains no data and no credential form — all data paths behind it require a session; (b) narrow actuator exception: only status-only `/actuator/health` (`show-details: never`) on a separate internal management port per service, not routed by nginx and not published by compose; `/actuator/info` is not exposed over the web and the former hand-written `/health` controllers are replaced by health indicators, so no second unauthenticated status surface remains. | Must | Unauthenticated data request rejected; health probe answers status only on the internal management port. |
| FR-41 | Per-user authorisation is enforced server-side on every read path: `owner = sub` from the token; the owner and any admin flag never come from request input; the response when opening an entry returns the same uniform 404 for a foreign, not permitted entry as for an unknown ID (for non-admin users this covers every foreign entry; for `admin` the entries not permitted are exactly those with status `timeout`, FR-42); visibility of a row in the history list is unaffected. | Must | On opening: foreign and unknown indistinguishable. |
| FR-42 | `admin` may open entries of other users via `GET /api/results/{correlationId}` when their status is `done` or `error`; an entry with status `error` is treated like a regular result entry. A stored entry with status `error` keeps `result` as `null`, and its error object carries only the generic code under FR-38 and FR-39, never an exception message, a stack trace or an internal path. Entries with status `timeout` are refused to `admin` and readable only by the submitting user, also against `admin`; `admin` sees foreign timeout rows in the history list but opening them is refused under FR-41; the response on opening does not distinguish a foreign timeout entry from an unknown ID, and the row's visibility in the history list is unaffected. | Must | Admin opens `done`/`error`; `timeout` refused uniformly. |
| FR-43 | The write path derives the owner from the token `sub`, never from request input. | Must | Forged owner input has no effect. |
| FR-44 | Each history row carries `status`, `correlationId` and `owner` in addition to the existing fields (section 4). | Must | All three fields present per row. |
| FR-45 | Existing entries from M1 to M3 without an owner are assigned to the admin user; the migration deletes nothing and keeps no entry invisible (this note is migration-only). | Must | Ownerless rows appear as admin entries. |
| FR-46 | Sign-in happens on the IdP login page; the WebUI has no login form of its own. | Must | No WebUI login form; IdP page is the login. |
| FR-47 | Session: no refresh token in `localStorage`; access token in memory only; HttpOnly, Secure and SameSite cookie anchor; RP-initiated logout ends the IdP and application sessions, stops polling and requires a new sign-in for protected views; silent refresh of an expiring token until the IdP session ends is intended product behaviour (PDR-001, Q4), but the mechanism is not proven (ADR-013); its verification condition is set in story 34.5. | Must | Logout ends both sessions; no token in `localStorage`. |
| FR-48 | Receiving services check `iss`, `exp`, their own `aud` and `typ: at+jwt`, and never accept an `id_token` as a bearer token; all user paths (read and write) reject a token without `sub`. Exception: the OTLP collector performs no `typ` check; there the `id_token` separation rests on FR-52 (own audience, no `typ` check by the extension 0.167.0; TASK-59, option (c)). | Must | Wrong `aud`/`typ` or missing `sub` rejected (collector: wrong `aud`). |
| FR-49 | One OIDC client per workload, with its own audience and the smallest scope; a service token identifies a client, not a user, and carries no end-user role; service-to-service authorisation uses the workload client, its audience and scope, not `sub`. | Must | Each hop proves its workload identity. |
| FR-50 | The frontend exchanges the signed-in user's token for a token carrying the backend audience and the user's `sub` unchanged; the backend requires its own audience and rejects a token without `sub` on user paths; if the exchange fails the request is rejected, with no fallback to a service token without user context. | Must | Backend enforces `owner = sub` from the exchanged token. |
| FR-51 | The cleanup job acts under its own client without a user context, has no write access to the user assignment and never appears as an author in a user's history. | Must | No cleanup author in history. |
| FR-52 | The OTLP endpoint requires a valid token for its own audience, separate from the API access token and never the API token; no scope is assigned or enforced for this machine-to-machine endpoint; telemetry without a valid token is silently dropped while calculation continues and the user is not told. An `id_token` does not carry this own audience and is dropped at the collector on audience grounds; the collector extension (0.167.0, go-oidc) performs no `typ` check (TASK-59, option (c), decided by the human). | Must | Invalid telemetry dropped; calculation unaffected. |

## 4. Interfaces

### REST (via nginx `/api/`)

All REST endpoints require an authenticated user context
(FR-40, FR-48). The owner is always derived from the token
`sub`, never from request input (FR-43).

- `POST /api/calculate` — body `{"a":str,"b":str,"operator":str}`.
  Returns `202 {"correlationId":str}` (UUID). `400` on input error
  with error object `{"code":str,"message":str}`.
- `GET /api/results/{correlationId}` — returns `202` while pending;
  `200` with `{"status":"done|error|timeout",`
  `"result":str|null,"errorCode":str|null}` once resolved; `404`
  for an unknown or already cleaned-up ID.
  Polling endpoint. The read rule of FR-41 and FR-42 applies:
  `owner = sub` is enforced server-side; `admin` may open other
  users' entries with status `done` or `error` but not those
  with status `timeout`; every
  refusal is the same uniform `404` as for an unknown ID, so the
  caller cannot tell a forbidden timeout entry from an unknown
  ID (FR-30). For an entry with status `error`, `result` is
  `null` and `errorCode` carries only the generic code
  (FR-38, FR-39, FR-42); an entry with status `timeout` has
  `result` as `null` and `errorCode` `TIMEOUT`.
- `GET /api/history` — returns, per row,
  `{id,a,b,operator,result,status,correlationId,owner}`:
  `user1` and `user2` see their own newest 10 entries; `admin`
  sees all users' entries under the union rule decided in PDR-001
  (FR-15, FR-18, FR-44; no fixed total row count is specified here).
  `admin` sees foreign timeout rows in this list but cannot open them
  (FR-42).

### Static WebUI shell and actuator (FR-40 interpretation)

- The static WebUI shell is served by nginx without authentication; it
  contains no calculation or history data and no credential form. Sign-in
  happens on the IdP login page (FR-46); once the shell is loaded, every
  `/api/` call without a session is rejected.
- `/actuator/health` is the only exposed actuator endpoint: aggregate
  status only (`show-details: never`) on a separate internal management
  port per service (frontend, backend, operator service), not routed by
  nginx and not published to the host by compose. `/actuator/info` is not
  exposed over the web. The hand-written `/health` controllers are
  replaced by health indicators contributing to this endpoint.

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

Token carrier on the SOAP and JMS hops is not fixed in this
specification; concrete client, audience and scope values per
workload likewise remain design detail (ADR-012, section 10).
Hops without a user reference carry the calling workload's
service token (FR-49); the user context reaches the backend as
the exchanged token of FR-50.

### OTLP (via nginx `/otlp/`)

- nginx passes the `Authorization` header to the collector
  unchanged (ADR-014).
- The collector requires a valid token for its own audience
  (FR-52). Telemetry without a valid token is silently
  dropped; calculation continues and the user notices nothing.

## 5. Data model

Table `CALCULATION` (H2):

| Column | Type | Notes |
|--------|------|-------|
| `id` | `BIGINT` | PK, auto-increment |
| `a` | `VARCHAR(255)` | first operand |
| `b` | `VARCHAR(255)` | second operand |
| `operator` | `VARCHAR(8)` | add, sub, mul, div |
| `result` | `VARCHAR(255)` | computed result; nullable, `null` for `error` rows (FR-42) |
| `error_code` | `VARCHAR(255)` | generic error code; stored `error` content leaves `result` `null` |
| `created_at` | `TIMESTAMP` | row creation time |
| `owner` | `VARCHAR(255)` | submitting user's `sub`, derived from the token (FR-43) |
| `status` | `VARCHAR(255)` | `pending` (not stored; HTTP 202, section 4), `done`, `error` or `timeout` (section 4) |
| `correlation_id` | `VARCHAR(255)` | correlation ID of the calculation (FR-32) |

Index on `id` descending for history queries. Every calculation stored.
Schema initialised on startup. An entry with status `error`
stores no result text: `result` remains `null` and only the
generic error code is kept (FR-42).

Per-user attribution (M4): the write path stores the token
`sub` as `owner`, never a value from request input (FR-43).
Existing entries from M1 to M3 without an owner are assigned
to the admin user by the migration; the migration deletes
nothing and keeps no entry invisible (FR-45, migration-only).

Display and retention are two different rules. Display
(FR-18): `user1` and `user2` see their own newest 10 entries;
`admin` sees all users' entries under the union rule decided in
PDR-001 (no fixed total row count is specified here). Retention
(FR-19, FR-35): the newest 10 entries are kept for `user1` and
`user2`; the entries of the admin user are kept in full and are
not truncated to the entries shown per user. The cleanup job groups
the stored rows by their stored `owner` column and takes the one
exempt admin `sub` from the bootstrap-written properties file
together with its marker and generation (fail closed on a missing
or mismatched file; it never reads the IdP and acts under its own
service identity without a user context, FR-51). Dry-run (the
default) prints per-owner counts and deletions; `--apply` asks for
interactive confirmation and refuses without a terminal.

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
| NFR-18 | Multi-user operation in scope since M4 (FR-22). | Scope | M4 multi-user |
| NFR-19 | Version source is the `VERSION` file. | Versioning | VERSION |
| NFR-20 | Observability: OTLP via nginx; trace tag injection; collector exports. | Observability | as specified |
| NFR-21 | Tools installed project-locally; no global installs. | Tooling | local only |
| NFR-22 | Milestone workflow M0-M4; GitHub upload after each milestone via merged PRs. | Process | M0-M4 |
| NFR-23 | Development starts only after human approval of the concept. | Process | approved |
| NFR-24 | Credentials for H2/Artemis come from env vars or untracked local config; no committed defaults or passwords. | Security | env only |
| NFR-25 | Container hardening: non-root, read-only root filesystem, dropped capabilities. | Container | hardened |
| NFR-26 | Reply queue backlog bounded by 4 s TTL and a max of 1000 messages or 10 MB; when the bound is reached new publishes fail with a generic error. DB growth depends on the manual cleanup job. | Performance | 1000 msg / 10 MB |
| NFR-27 | TLS: step-ca as its own container, JWK provisioner without ACME, short-lived leaf certificates (about 24 h); nginx remains the TLS terminator on port 8443; renewal reloads nginx; the dev CA is the trust anchor for tests, scripts and the IdP upstream check, without disabling certificate verification globally. | Security | HTTPS 8443 via step-ca |
| NFR-28 | The IdP runs in compose behind nginx; only the required OIDC paths are exposed and admin paths stay blocked; the upstream is verified against the step-ca trust anchor instead of disabling verification. | Security | OIDC paths only |
| NFR-29 | Bootstrap secrets for the IdP and the step-ca provisioner key come from environment variables or unversioned read-only mounted files; they land neither in the repository nor in the image (extends NFR-24). The same protection covers the OIDC client secrets of the workloads and the credentials for the IdP admin API (invariant I7). | Security | env / read-only mounts |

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
- **Given** more than 10 calculations by one user, **when** that
  user's history is shown, **then** only their newest 10 appear,
  newest first; **`admin`** sees all users' entries under the union
  rule in PDR-001 (FR-18).
- **Given** an unauthenticated caller, **when** calculating or
  reading history, **then** the request is rejected and no
  calculation or history entry is disclosed (FR-40).
- **Given** `user1`'s result ID, **when** `user2` opens it,
  **then** the response is the same uniform 404 as for an
  unknown ID (FR-41, FR-30).
- **Given** `user1`'s entry with status `done` or `error`,
  **when** `admin` opens it, **then** it is returned (FR-42).
- **Given** `user1`'s timeout entry, **when** `admin` tries to
  open it, **then** the same uniform 404 as for an unknown ID is
  returned, while `user1` can still open their own entry
  (FR-42).
- **Given** ownerless entries from M1 to M3, **when** the
  migration has run, **then** they appear as entries of the
  admin user and none was deleted by the migration (FR-45).
- **Given** more than 10 entries of `user1` and many `admin`
  entries, **when** retention is applied, **then** the newest
  10 of `user1` are kept and all admin entries remain (FR-19).
- **Given** telemetry without a valid token, **when** it is
  sent to `/otlp/`, **then** it is silently dropped and the
  calculation still succeeds without any user notice (FR-52).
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

### M4 delta traceability (TASK-34.3)

- FR-15, FR-18, FR-19, FR-35, sections 4 and 5 (per-user
  history, display and retention): TASK-34.2 (PDR-001,
  Q1, Q2, C1, C4), specified here by TASK-34.3.
- FR-22, NFR-18, section 1 non-goals, section 2 actors:
  TASK-34.2 (PDR-001, decided items 1 and 2), TASK-34.3.
- FR-30, FR-41, FR-42, FR-43: TASK-34.1 review findings
  routed to TASK-34.3, TASK-34.2 (PDR-001 C2, as amended
  2026-12-13; conditions R3, R5), invariant I1.
- FR-44: TASK-34.2 conditions C10 and R2, TASK-34.3.
- FR-45: TASK-34.2 (PDR-001 C3), condition R6, TASK-34.3.
- FR-40, FR-46, FR-48, FR-49, FR-50, FR-51: TASK-34.4
  (ADR-010, ADR-012), invariants I2 and I3.
- FR-47: TASK-34.4 (ADR-013), TASK-34.2 (PDR-001 Q4),
  invariant I4.
- FR-52: TASK-34.4 (ADR-014), TASK-34.2 (PDR-001 Q3),
  invariant I5 as amended by ADR-014.
- NFR-27: TASK-34.4 (ADR-011), invariants I6 and I8.
- NFR-28: TASK-34.4 (ADR-010), invariant I6.
- NFR-29: invariant I7, TASK-34.4 (ADR-010, ADR-011).

### Requirements not tied to an acceptance criterion

- FR-10: generic SOAP fault contents; criterion 18 covers
  SOAP/WSDL, not fault content.
- FR-27: page CSP — hardening, no criterion in concept.md
  section 2 covers it.
- FR-33: H2 schema initialisation on startup; criterion 11
  names H2, not schema initialisation.
- FR-37: dispatch seam; no criterion covers it (criterion 13
  only names the M3 routing milestone in passing).
- FR-38: REST error schema `{code, message}`; no criterion
  covers the error response schema.
- FR-39: complete error path (error replies, generic 503);
  no criterion covers error behaviour.
- NFR-15: CSP security hardening; no criterion in concept.md
  section 2 covers it.
- NFR-16: own, non-default H2/Artemis credentials; criterion
  11 names the products, not credentials.
- NFR-24: credentials from env vars or untracked config;
  no criterion covers credential sourcing.
- NFR-26: bounded reply-queue backlog (1000 messages / 10 MB);
  no criterion sets a queue bound.

## 10. Open points

- REST polling path and JSON field names: finalised and implemented.
  `POST /api/calculate` answers `202` with `{"correlationId": ...}`;
  polling is `GET /api/results/{correlationId}` (`202` with
  `{"status": "pending"}` while pending, otherwise `200` with
  `{"status", "result", "errorCode"}`); the history is
  `GET /api/history` with rows `{id, a, b, operator, result, status,
  correlationId, owner}`. Error bodies are `{"code", "message"}`
  (`ApiModels.java`, `CalculationController.java`). The status values
  are `pending`, `done`, `error` and `timeout` (`PendingResults.java`).
- Queue names: finalised. The JMS reply queue is `calculator.results`
  (`CalculationContract.REPLY_QUEUE`, `CalculationContract.java:30`);
  the one-way SOAP request reaches the backend over HTTP at `/ws`.
- `scratch` + `jlink`: validated by the M0 spike (TASK-9, Done) and
  accepted in [ADR-004](adr/ADR-004-scratch-with-jlink.md); the runtime
  is built by `scripts/build-jlink-runtime.sh`.
- Multi-user operation (FR-22, FR-40 to FR-52) is implemented in M4
  (TASK-34, Done 2026-12-15); the former M4 questions are answered in
  the M4 documents:
  - Per-user retention is implemented (section 5): the cleanup job
    groups stored rows by `owner` and takes the exempt admin `sub`
    from the bootstrap properties file (marker and generation,
    fail closed; PDR-001 C4, TASK-48 decision).
  - Token carrier on the SOAP and JMS hops, and audience and scope
    per workload:
    [ADR-012](adr/ADR-012-token-propagation-service-to-service.md)
    with addendum (TASK-34.4.9).
  - Session store and cookie: a server-side Servlet `HttpSession`,
    absolute bound 8 h and idle bound 1 h (`SessionPolicy.java:21-22`);
    [ADR-013](adr/ADR-013-session-storage.md) with addendum
    (TASK-34.4.10, TASK-47 decision).
  - Browser OTLP token:
    [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md), minted at
    `POST /api/otlp-token` (`OtlpTokenController.java:43`).
  - Concurrent requests of several users are isolated per user in
    stories 34.5 and 34.6 (PDR-001, Q2). The reply-queue backlog
    (NFR-26) remains a documented accepted limitation; the human
    decided on 2026-12-19 (TASK-55, Done) against an automated
    exhaustion test (option 1A).
  - The operational core of step-ca (JWK provisioner, renewal daemon
    with reload, fallback):
    [ADR-011](adr/ADR-011-step-ca-tls-termination.md), story 34.7.
  - Silent refresh: [ADR-013](adr/ADR-013-session-storage.md), FR-47,
    story 34.5.
  - Bootstrap of `allowed_resources` via the IdP admin API:
    [ADR-010](adr/ADR-010-rauthy-as-identity-provider.md),
    [ADR-012](adr/ADR-012-token-propagation-service-to-service.md),
    stories 34.5 and 34.7.
  - The FR-40 interpretation for the static WebUI shell and the
    actuator endpoints is decided and recorded in FR-40 and section 4
    (TASK-34.7.11): status-only `health` on internal management ports
    only, `info` not exposed over the web, no actuator path routed by
    nginx (NFR-14 holds).

## 11. References

- [docs/index.md](index.md) — documentation index
- [docs/concept.md](concept.md) — approved concept
- [docs/architecture.md](architecture.md) — architecture
- [concept-authentication.md](concept-authentication.md) —
  M4 rough concept, invariants I1 to I8
- [PDR-001](pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — multi-user roles and per-user history decisions
- [ADR-010](adr/ADR-010-rauthy-as-identity-provider.md) to
  [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md) —
  IdP, TLS, token propagation, session, OTLP endpoint

## 12. Change history

| Date | Version | Change | Author |
|------|---------|--------|--------|
| 2026-12-11 | 0.1.0 | Initial specification | Documenter |
| 2026-12-12 | 1.0.0 | M4 delta (TASK-34.3): Authentication, authorisation, multi-user, TLS and OTLP protection (FR-40 to FR-52, NFR-27 to NFR-29). Implementation of this delta is still outstanding; milestones M1 to M3 are released as 1.0.0. | Governance |
| 2026-12-13 | 1.0.0 | Admin read rule per status (`done`/`error` openable by `admin`, `timeout` refused), PDR-001 amendment of 2026-12-13, header status, NFR-22 and version column aligned | Governance |
| 2026-12-14 | 1.0.0 | FR-40 interpretation recorded (static WebUI shell unauthenticated, actuator exception: status-only `health` on internal management ports, `info` not exposed); header status and admin-view wording aligned with the M4 implementation in story 34.7 (TASK-34.7.11) | Governance |
