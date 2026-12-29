# Architecture — Distributed Calculator

[README](../README.md) → [docs/index.md](index.md) → **architecture.md**

## 1. Overview

The Distributed Calculator is a local, multi-user demo of a distributed
calculation. A browser talks HTTPS to nginx on port 8443. nginx serves the
static WebUI and proxies `/api/`, `/oauth2/`, `/login/` and `/logout` to the
frontend, `/otlp/` to the OTel Collector, and only the required OIDC paths
to the Rauthy identity provider, whose login page is the sign-in page. The
frontend exposes the REST API, validates input, sends the calculation
one-way over SOAP (correlation ID in the SOAP header) to the backend, and
reads the current result from Artemis and the per-user history from H2. The
backend computes, writes H2 and Artemis; the earlier M3 design adds a
dispatch to stateless per-operator microservices over an internal
HTTP/JSON hop, which is not part of the current Restart v2 slice.

**Restart v2 status.** All calculator software was removed on 2026-12-28
and rebuilt from the specification. The implemented product slices are
the backend walking skeleton (TASK-156.3.2) and the frontend walking
skeleton (TASK-156.3.3); the WebUI, operator services, IdP, TLS
termination, collector and compose stack described in sections 3 to 8 are
target architecture from the earlier milestones and are not present in
the current checkout.

It is a Java 25 Maven multi-module project (modules `contract`, `backend`,
`frontend` and `backend/operator-service`) built on Spring Boot 4.2.0. The
repository atlas is [codemap.md](codemap.md); the generated maps
[../codemap.md](../codemap.md) and the per-module `codemap.md` files hold
the directory-level detail.

## 2. Context and goals

- **Business context:** a compact demo that shows one calculation flowing
  through browser UI, REST, SOAP, JMS, a database and a message queue end
  to end, and a reusable, observable reference for distributed calculation
  runnable locally and in CI ([PROJECT.md](PROJECT.md) section 2).
- **Technical goals:** whole-number arithmetic, asynchronous SOAP with a
  JMS request-reply, per-user history, observability via OTLP, containers
  via `podman compose` and Java services on `scratch` with `jlink`
  (`PROJECT.md` section 3, NFR-7).
- **Quality attributes:** a single entry point (NFR-14), a shipped CSP
  (NFR-15), a bounded operand length (NFR-17), hardened containers
  (NFR-25), a bounded reply-queue backlog (NFR-26), HTTPS via step-ca
  (NFR-27), an IdP behind nginx with only OIDC paths (NFR-28) and secrets
  outside the repository (NFR-29). The full list is in
  [SPECS.md](SPECS.md) section 7.

## 3. System context (C4 Level 1)

| Actor/System | Description | Relationship |
|--------------|-------------|--------------|
| Browser user (`admin`, `user1`, `user2`) | Human using the calculator | Signs in at the IdP, submits calculations, reads own history |
| Rauthy identity provider | OIDC provider in the compose stack | Hosts the login page, issues access, ID and refresh tokens |
| step-ca | Local certificate authority in the compose stack | Issues short-lived leaf certificates for nginx |
| `otel-tui`, `otel-mcp` | Observability backends on the host | Receive the collector's OTLP exports |
| GitHub Actions | CI | Builds and tests the Maven project (NFR-10) |

The system under consideration is the compose stack plus the static WebUI:

```text
browser --> nginx :8443 (TLS, WebUI, reverse proxy)
              |-- /api/, /oauth2/, /login/, /logout --> frontend
              |-- /otlp/                           --> otel-collector
              |-- required OIDC paths              --> idp (Rauthy)
            frontend --> backend (SOAP one-way) --> operator-* (HTTP/JSON)
            frontend <--> H2, Artemis;  backend --> H2, Artemis
browser <--> idp login page (through nginx)
step-ca --> nginx (leaf certificates, reload after renewal)
otel-collector --> otel-tui / otel-mcp (host)
```

## 4. Containers/components (C4 Level 2/3)

| Container/Component | Responsibility | Technology |
|---------------------|----------------|------------|
| nginx (`webui`) | Sole entry point and TLS terminator on 8443; serves the static WebUI; proxies `/api/`, `/oauth2/`, `/login/`, `/logout`, `/otlp/` and the OIDC paths; injects the trace tag | nginx 1.27.5 |
| step-ca | CA with a JWK provisioner (no ACME); issues about 24 h leaf certificates | step-ca 0.28.1 |
| IdP | Login page, OIDC endpoints, three users, two roles | Rauthy 0.38.3 |
| frontend | REST API, input validation, SOAP client, JMS reply consumer, H2 reader, BFF session, token exchange, OTLP token endpoint | Spring Boot 4.2.0 |
| backend | One-way SOAP endpoint `calculate` at `/ws`, `BigInteger` computation, H2 persistence, Artemis reply publish; router and owner enforcement are target design | Spring Boot 4.2.0 |
| `operator-add/sub/mul/div` | One stateless operator per instance, selected by `CALCULATOR_OPERATOR` | Spring Boot 4.2.0 |
| H2 | Calculation history in TCP server mode with a restricted frontend role | H2 2.5.252 |
| Artemis | Broker carrying the current result on the reply queue | ActiveMQ Artemis 2.57.0 |
| otel-collector | Receives authenticated OTLP via nginx, exports to `otel-tui` and `otel-mcp` | OpenTelemetry Collector 0.167.0 |
| cleanup | Manual CLI job applying the retention rule | Spring Boot |

Component packages (from the generated codemaps):

- `frontend`: `api` (REST layer), `validation`, `soap` (outbound client and
  token exchange), `reply` (JMS consumer), `pending` (in-memory in-flight
  store), `history` (H2 read access), `cleanup`, `config`, `session`, `otlp`.
- `backend`: `ws` (SOAP endpoint, one-way dispatcher servlet, WSDL
  configuration, generic fault resolver), `calculation` (arithmetic and
  H2 persistence), `reply` (JMS reply publisher).
- `contract`: protocol constants and the exchanged request/response DTOs.

### Services view

```text
browser --HTTPS :8443--> webui (nginx)
webui  --/api/, /oauth2/, /login/, /logout--> frontend (BFF)
webui  --/otlp/--> otel-collector
webui  --/auth/v1/<OIDC paths>--> idp (Rauthy)
frontend --SOAP one-way (mTLS, exchanged token)--> backend
backend  --HTTP/JSON (mTLS, service token)--> operator-add|sub|mul|div
frontend --JDBC read/write--> h2   backend --JDBC write--> h2
frontend <--JMS reply-- artemis     backend --JMS publish--> artemis
cleanup  --JDBC delete--> h2
```

The WebUI is static and makes no authorization decision; every
`/api/` path is protected by the frontend. The security view of
this picture is in
[Security architecture and threat model](security-architecture.md).

### Backend walking skeleton (Restart v2)

The implemented backend slice (TASK-156.3.2) covers the SOAP contract and
the local calculation path:

- **Endpoint:** one-way operation `calculate` at `POST /ws` (SOAP 1.1,
  namespace `urn:mcchaos:calculator`, element `calculationRequest`). The
  hand-maintained WSDL is served from
  `contract/src/main/resources/ws/calculator.wsdl`. An accepted request
  answers HTTP `200` with no SOAP response element; the Spring WS default
  `202` is mapped to `200`.
- **Protocol headers:** `correlationId` is required in the SOAP header; a
  missing or blank value is rejected before any write. Optional
  `traceparent` and `tracestate` headers continue the incoming W3C trace.
- **Calculation rules:** `CalculationService` parses the operands as
  `BigInteger`; operands must match `-?[0-9]+` and the operator must be
  one of `add`, `sub`, `mul`, `div`. Integer division truncates toward
  zero. A zero operand is rejected with `INVALID_OPERAND`; the defensive
  divisor guard returns `DIVISION_BY_ZERO`. The backend does not enforce
  an operand length limit (FR-34).
- **Persistence and reply:** the endpoint computes, writes the row and
  only then publishes the reply, so a failed insert never produces a
  reply. `CalculationRepository` stores `done` or `error` rows in the H2
  `calculation` table (schema initialised on startup) with a unique
  `correlation_id` and `owner = null` until M4 authentication. The reply
  is a JMS `TextMessage` with the XML root `calculationResponse` in the
  contract namespace (either `result` or `errorCode`), sent to
  `calculator.results` with `JMSCorrelationID` set to the correlation ID,
  the boolean property `error` and a 4 s TTL.
- **SOAP faults:** a `ProtocolException` (missing or blank correlation
  ID, non-SOAP request) becomes a generic client fault `Invalid request`;
  any other endpoint exception becomes a generic server fault
  `Internal error`. Neither exposes internals; a protocol error writes
  nothing and publishes no reply.
- **Message hardening:** `WebServiceConfig` installs a
  `SaajSoapMessageFactory` with a 1 MB maximum message size; SAAJ
  rejects DOCTYPE and external entities and leaves XInclude unprocessed.
  `WebServiceConfigMessageFactoryTest` covers the size limit, external
  general and parameter entities, XInclude and a small-message control.

### Frontend walking skeleton (Restart v2)

The implemented frontend slice (TASK-156.3.3) adds the REST API, the
outbound SOAP client, the JMS reply consumer, the in-memory pending store
and the H2 reader and timeout-row writer:

- **REST validation:** `InputValidator` reads `a`, `b` and `operator` as
  JSON strings from an object body. Operators are allow-listed (`add`,
  `sub`, `mul`, `div`); operands must match `-?[0-9]+`, contain at most
  100 digits and must not be zero. Errors are `400` with `{code,
  message}` and the generic codes `INVALID_REQUEST`, `UNKNOWN_OPERATOR`,
  `INVALID_OPERAND` and `OPERAND_TOO_LONG`; nothing is sent, written or
  published. Accepted requests get a UUID correlation ID and
  `202 {correlationId}`.
- **SOAP client:** `SoapClient` builds a SOAP 1.1 envelope with SAAJ
  against the contract namespace (`calculationRequest`, `a`, `b`,
  `operator`) and posts it to the backend base URI plus `/ws` with the
  `correlationId` header and optional `traceparent`/`tracestate`
  headers. It uses a 2 s connect and 5 s request timeout and requires
  HTTP `200`. A non-200 response or transport failure aborts the armed
  reply consumer, removes the pending entry and answers a generic `503`
  without writing a row.
- **Reply consumer:** `ReplyConsumer` opens one JMS connection, session
  and consumer per request before the SOAP send. The consumer selects on
  `JMSCorrelationID` on `calculator.results` and waits on a daemon
  executor until the reply arrives or the deadline expires. The reply
  must be a `TextMessage` whose XML root is `calculationResponse` in the
  contract namespace; `ReplyXmlParser` disables DTD, XXE and external
  entities, caps the message at 1 MB and treats malformed content as no
  reply.
- **Timeout and persistence:** the deadline is `calculator.reply-timeout`
  (default `4s`). On expiry the in-memory entry becomes `TIMEOUT` and
  `HistoryRepository.saveTimeout` inserts a `timeout` row (`result` and
  `owner` null, `error_code` `TIMEOUT`, `resolved_at` set); an existing
  row for the same correlation ID is superseded to `timeout`. Late
  replies are ignored. A `timeout` entry stays readable for the 60 s grace
  period, a sweep removes resolved in-memory entries every 5 s, and after
  the grace period `GET /api/results/{correlationId}` answers `404` for a
  timeout entry. Stored `done` and `error` rows remain readable.
- **Results and history:** `GET /api/results/{correlationId}` answers
  from the in-memory snapshot first (`202` pending, `200` with
  `{status, result, errorCode}` resolved) and then from the stored row.
  `GET /api/history` returns the newest 10 rows ordered by `id`
  descending with `{id,a,b,operator,result,status,correlationId,owner}`.
  H2 read failures answer a generic `503`.
- **Schema and scope:** the frontend does not initialise a schema in
  production (`spring.sql.init.mode: never`);
  `frontend/src/test/resources/schema.sql` is a test copy of the backend
  schema. The slice has no authentication, session, owner filter or
  token exchange yet, no WebUI and no compose services. Open for later
  slices: M4 session and token propagation, owner-aware reads, the WebUI
  and compose integration.

## 5. Data model

**Entities:** one table, `calculation`
(`backend/src/main/resources/schema.sql`):

| Column | Type | Rule |
|--------|------|------|
| `id` | `BIGINT` | auto increment, primary key |
| `a`, `b` | `VARCHAR(255)` | operands as decimal strings, not null |
| `operator` | `VARCHAR(8)` | `add`, `sub`, `mul`, `div` |
| `result` | `VARCHAR(255)` | nullable, `null` for an `error` row |
| `created_at` | `TIMESTAMP` | write time set on insert |
| `owner` | `VARCHAR(255)` | nullable; `null` until M4 authentication binds the token `sub` |
| `status` | `VARCHAR(255)` | `done`, `error` (backend slice) or `timeout` (frontend) |
| `correlation_id` | `VARCHAR(255)` | not null, unique |
| `error_code` | `VARCHAR(255)` | generic code for error and timeout rows |
| `resolved_at` | `TIMESTAMP` | stamps the resolution decision |

- **Relationships:** no foreign keys; the per-user view is derived from
  `owner`, the admin union from the admin flag of the caller.
- **Persistence:** the backend owns the schema and initialises it from
  `backend/src/main/resources/schema.sql` on startup. In the Restart v2
  slice the default datasource is in-memory H2
  (`jdbc:h2:mem:calculator`). The frontend keeps only a test copy of the
  schema (`frontend/src/test/resources/schema.sql`), leaves
  `spring.sql.init.mode` at `never` in production and writes timeout rows
  into the same table. H2 in TCP server mode with the restricted
  `FRONTEND_CALC` role is target design. Details and the read rule:
  [per-user history design](design-per-user-history-and-test-design.md).
- **Retention:** the newest 10 entries per non-admin owner, all admin
  entries; the cleanup job is a dry-run by default and deletes only with
  `--apply`.

## 6. Interfaces

| Interface | Type | Description |
|-----------|------|-------------|
| `POST /api/calculate` | HTTP/JSON | Validates input, arms the reply consumer, sends the SOAP request, answers `202 Accepted` with the correlation ID |
| `GET /api/results/{correlationId}` | HTTP/JSON | Polls the in-memory snapshot for its owner, then the stored row; every refusal is a uniform 404 |
| `GET /api/history` | HTTP/JSON | Per-user history; the admin view follows PDR-001 |
| `GET /api/session` | HTTP/JSON | Subject and roles of the BFF session, `401` without a session |
| `GET /api/csrf` | HTTP/JSON | CSRF header name, parameter name and token |
| `POST /logout` | HTTP | Ends the application session and redirects to the IdP end-session endpoint with `id_token_hint` |
| `POST /api/otlp-token` | HTTP/JSON | Short-lived OTLP browser token with its own audience |
| `calculate` | SOAP/XML, one-way | frontend to backend at `/ws`, namespace `urn:mcchaos:calculator`, element `calculationRequest`, `correlationId` and optional `traceparent`/`tracestate` in the SOAP header |
| Reply message | JMS | Queue `calculator.results`, XML `calculationResponse`, selector on `JMSCorrelationID`, boolean `error` property, 4 s TTL |
| `POST /calculate` | HTTP/JSON | backend to operator service, payload `{a,b,operator}`, 1 s connect and read timeout |
| `/otlp/` | OTLP/HTTP | browser to collector via nginx with a Bearer token for the collector audience |
| OIDC endpoints | HTTP | browser and services to Rauthy through nginx, only the required paths exposed |

Only `POST /api/calculate`, `GET /api/results/{correlationId}` and
`GET /api/history` are implemented in the Restart v2 frontend skeleton;
they run without authentication, session or owner filter.

The shared SOAP contract lives in
`contract/src/main/java/io/github/mcchaos/distributedcalculator/contract/`
(`CalculationContract`, `CalculationRequest`, `CalculationResponse`,
`CorrelationHeader`), with the hand-maintained WSDL at
`contract/src/main/resources/ws/calculator.wsdl` (namespace
`urn:mcchaos:calculator`, one-way operation `calculate`).

## Data flow (end to end)

Calculation:

```text
browser --POST /api/calculate--> nginx --> frontend
frontend: validate, owner = sub, correlation UUID, arm consumer,
          record timeout decision
frontend --SOAP one-way (correlation ID)--> backend
backend: verify token, compute (local or operator-*), write H2,
         publish reply
backend --JMS reply--> calculator.results --selector--> frontend consumer
browser --GET /api/results/{id} (poll)--> frontend: pending, then H2
frontend --H2 per-user read--> browser: GET /api/history
```

1. The browser posts the operands through nginx; the BFF session supplies
   the authenticated user.
2. The frontend validates the input, binds the owner from the token `sub`,
   generates a correlation UUID, arms the JMS consumer, records the timeout
   decision and sends the one-way SOAP request.
3. The backend verifies the token, computes locally or through an operator
   service, writes the row to H2 and publishes the reply to
   `calculator.results`.
4. The frontend consumer receives the reply by correlation-ID selector and
   updates the in-memory pending store.
5. The browser polls `GET /api/results/{correlationId}`; the frontend
   answers from the pending snapshot for its owner, then from the stored
   row under the read predicate.
6. `GET /api/history` reads the per-user history; the admin view follows
   PDR-001.
7. At 4 s without a reply the entry becomes `timeout`; a periodic sweep
   removes resolved entries only after a 60 s grace period (FR-28,
   FR-29, FR-31).

Sign-in and telemetry:

1. The browser opens `https://localhost:8443` and gets the static shell
   without data.
2. The sign-in entry point redirects through nginx to the IdP login page
   (only the required OIDC paths are exposed).
3. After the login the IdP redirects back to the frontend with an
   authorization code (PKCE); the frontend exchanges it, stores the session
   server-side and sets an `HttpOnly`, `Secure` cookie.
4. `GET /api/session` reports subject and roles, `GET /api/csrf` hands the
   CSRF token.
5. `POST /logout` ends the session and redirects to the IdP end-session
   endpoint with `id_token_hint`.
6. For telemetry the WebUI requests a short-lived token from
   `POST /api/otlp-token` and sends OTLP to `/otlp/`; the collector checks
   the audience and silently drops invalid telemetry while calculation
   continues (FR-52).

## 7. Deployment and operation

- **Environments:** local `podman compose` stack and GitHub Actions CI.
- **Former deployment:** The `podman-compose.yml` stack was removed in
  Restart v2. Its service inventory is historical, not a current deployment:
  `frontend`, `cleanup`, `backend`, `operator-add`, `operator-sub`,
  `operator-mul`, `operator-div`, `h2`, `db-init`, `db-init-gate`,
  `artemis`, `otel-collector`, `step-ca`, `idp`, `idp-bootstrap`,
  `idp-bootstrap-gate` and `webui`.
- **Observability:** see [Observability concept](observability.md). The
  entry point is nginx, which injects a trace tag into the initial HTML and
  forwards `/otlp/` to the collector.

### Infrastructure view

```text
host
  |  published: webui 8443:8443 only
  v
calc-net (compose bridge, not published)
  entry:  webui (nginx, TLS terminator)
  apps:   frontend, backend, operator-add, operator-sub,
          operator-mul, operator-div, cleanup (profile)
  data:   h2, artemis
  o11y:   otel-collector
  auth:   idp (Rauthy), step-ca
  init:   db-init -> db-init-gate, idp-bootstrap -> idp-bootstrap-gate

named volumes: h2-data, artemis-data, idp-data, idp-bootstrap-data,
               db-init-data
unversioned input: .operator-env (environment), secrets/ (read-only
                   mounts and environment files)

otel-collector --OTLP--> host tools (otel-tui / otel-mcp)
```

In the former deployment, every service ran on `calc-net` and only `webui`
published a host port. Per-service hardening was configured in
`podman-compose.yml`, removed in Restart v2. The security view is in
[Security architecture and threat model](security-architecture.md).

## 8. Cross-cutting concerns

- **Security:** every component authenticates, service-to-service included
  (FR-40). Resource servers check `iss`, `exp`, their own `aud` and
  `typ: at+jwt`, and never accept an `id_token` as a bearer token (FR-48).
  The owner always comes from the token `sub` (FR-43); the admin flag is a
  server-side role check (FR-41, FR-42). nginx is the only entry point, TLS
  comes from step-ca, the IdP upstream is verified against the step-ca
  trust anchor, and secrets stay outside the repository (NFR-27 to NFR-29).
  The full security view and the threat model per component are in
  [Security architecture and threat model](security-architecture.md).
  Decisions: [ADR-010](adr/ADR-010-rauthy-as-identity-provider.md),
  [ADR-011](adr/ADR-011-step-ca-tls-termination.md),
  [ADR-012](adr/ADR-012-token-propagation-service-to-service.md),
  [ADR-013](adr/ADR-013-session-storage.md),
  [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md) and
  [ADR-015](adr/ADR-015-mtls-between-services.md).
- **Error handling:** REST errors use `{code, message}` with generic
  codes. Invalid input is a `400` with no writes; a foreign or unknown entry
  is a uniform `404`; an Artemis or H2 outage is a generic `503`. Business
  errors travel as an error reply over the same reply queue and are never a
  SOAP fault or an HTTP `502`; SOAP faults occur only for protocol-level
  errors before message acceptance (FR-38, FR-39).
- **Configuration:** Spring Boot properties plus environment variables.
  Credentials for H2 and Artemis come from environment variables or
  unversioned local configuration (NFR-24); OIDC client secrets and the
  step-ca material live in the unversioned `secrets/` tree (NFR-29).

## M3 microservices view

In M3 the backend becomes a router. The frontend contract (SOAP over
Artemis) stays unchanged; the backend dispatches each calculation to a
stateless per-operator microservice over an internal HTTP/JSON hop.

```text
frontend (SOAP) -> backend (router) --HTTP/JSON, 1 s timeout--> operator-add/sub/mul/div
backend -> H2
```

- Router: `Calculator` interface with `LocalCalculator` (default) and
  `RemoteCalculator` (selected by `CALCULATOR_DISPATCH=remote`).
- Operator services: one image, one operator per instance, selected by
  `CALCULATOR_OPERATOR`; allow-listed operators only; stateless.
- Internal hop: `POST /calculate` with JSON `{a,b,operator}`, 1 s connect
  and read timeout (worst case 2 s), below the 4 s JMS reply budget.
  Transport failures, 5xx and unparseable bodies become
  `SERVICE_UNAVAILABLE`; business codes are preserved.
- Operator URLs are allow-listed; no user input is interpolated into
  routing.

## 9. Architecture decisions

Important decisions are documented as ADRs:
[docs/adr/README.md](adr/README.md)

## 10. Open questions

- None open in this document. Product-level open points are tracked in
  [SPECS.md](SPECS.md) section 10; the architecture decisions above are
  settled in the ADR directory.

## 11. References

- [docs/index.md](index.md) — documentation index
- [docs/PROJECT.md](PROJECT.md) — project overview
- [docs/SPECS.md](SPECS.md) — requirements and interfaces
- [docs/adr/README.md](adr/README.md) — Architecture Decision Records
- [docs/pdr/README.md](pdr/README.md) — Product Decision Records

## jlink spike

- Module set: java.base java.compiler java.datatransfer java.xml java.prefs
  java.desktop java.instrument java.logging java.management
  java.security.sasl java.naming java.net.http java.scripting
  java.security.jgss java.transaction.xa java.sql jdk.crypto.ec jdk.jfr
  jdk.localedata jdk.unsupported
- Runtime size: 73 MB (target/runtime); image size 93 MB
- Build script: scripts/build-jlink-runtime.sh (reproducible)
- Host libs copied into image: /lib64 (glibc + X11/AWT libs from ldd
  closure)
- Crypto-policies copied from host: /etc/crypto-policies (required by
  java.security include)
- Container /health JSON: `{"status":"ok","javaVersion":"25.0.4",
  "timeZone":"Europe/Berlin","locale":"de-DE","tmpWritable":true,
  "httpsStatus":200,"user":"email-mcp"}`
- User: real UID 1001:1001 (name from host passwd, not meaningful on scratch)
- Locale: de-DE proven with -Duser.language=de -Duser.country=DE; default en-US
- tmpfs: image requires a writable /tmp tmpfs mount (--tmpfs /tmp),
  otherwise startup fails
- Criteria:

  | Criterion | Result |
  |---|---|
  | status ok | PASS |
  | httpsStatus 200 | PASS |
  | timeZone Europe/Berlin | PASS |
  | tmpWritable true | PASS |
  | user UID 1001 | PASS |
  | locale de-DE (default en-US) | PASS |

- Rounds: 3 (round1: missing dynamic libs; round2: missing crypto-policies;
  round3: TZ/user.name via env, passed)
