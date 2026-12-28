# Verteilter-Taschenrechner-Java — Project Overview

[README](../README.md) → [docs/index.md](index.md) → **PROJECT.md**

## 1. Short description

Distributed Calculator: a browser UI, two Spring Boot services, a database
and a message queue, computing whole-number arithmetic distributively.

> **Restart v2 (2026-12-28):** At the human's direction in Workroot TASK-2,
> the previous software artifacts were removed. Development starts again
> from the existing documentation under M7 / TASK-156. The target picture,
> architecture and stack below remain specification and reference material.

| Field | Value |
|-------|-------|
| Project name | `Verteilter-Taschenrechner-Java` |
| Product name | Distributed Calculator |
| Status | Restart v2 in progress (M7 / TASK-156) |
| Owner | `mc-chaos` |
| Repository | `https://github.com/mc-chaos/Verteilter-Taschenrechner-Java` |
| Start date | 2026-12-11 |
| Target date | none |

## 2. Purpose and vision

- **Problem:** There is no compact demo that shows a calculation flowing
  through a browser UI, REST, SOAP, JMS, a database and a message queue
  end to end.
- **Vision:** A single local demo application where one calculation travels
  across several services and the result and history are shown separately.
- **Benefit:** A reusable, observable reference for distributed
  calculation across services, runnable locally and in CI.

## 3. Goals and non-goals

### Goals

- Demo of a distributed calculation with a WebUI.
- REST between WebUI and frontend.
- SOAP between frontend and backend.
- JMS request-reply for the current result.
- H2 database for calculation history.
- ActiveMQ Artemis as message broker.
- Observability via OpenTelemetry.

### Non-goals

- Multi-user support, authentication and authorization were non-goals
  until M4; since M4 they are in scope (three users, two roles;
  see [SPECS.md](SPECS.md) FR-22 and FR-40 to FR-52).
- Persistence beyond the demo.
- Microservices before milestone M3.

## 4. Scope

### In scope

- WebUI as static HTML plus vanilla JavaScript, served by nginx.
- Frontend and backend as Spring Boot services.
- H2 in TCP server mode.
- ActiveMQ Artemis.
- OTel Collector exporting to `otel-tui` and `otel-mcp`.
- Unit, integration, E2E and observability tests.
- CI via GitHub Actions.
- Containers via `podman compose`.
- Authenticated multi-user operation since M4: three users and two roles,
  IdP login page, per-user history
  ([PDR-001](pdr/PDR-001-multi-user-roles-and-per-user-history.md)).

### Out of scope

- Per-client reply queues.
- Production-grade persistence.
- Per-operator microservices before M3.

## 5. Stakeholders and roles

| Role | Name | Responsibility |
|------|------|----------------|
| Owner / developer | `mc-chaos` | Project owner and sole developer |
| Agent team | AI agent team | Implementation, review, documentation |

## 6. Architecture (overview)

nginx is the only entry point and terminates TLS on port 8443 with
short-lived certificates from the step-ca container in the compose
stack. It serves the static WebUI shell, proxies `/api/` (and the
login/logout paths) to the frontend, `/otlp/` to the OTel Collector
(authenticated entry), and only the required OIDC paths to the Rauthy
IdP, whose login page is the sign-in page; it injects a server-generated
trace tag into the initial HTML response. The frontend exposes REST to
the WebUI, validates input, sends the calculation one-way over SOAP to
the backend with a correlation ID, and reads the per-user history from
H2 plus the current result from Artemis. The backend computes, writes
to H2 and Artemis, and exposes a dispatch seam for M3. Service-to-service
calls authenticate with per-workload OIDC clients and audiences.

### Components

| Component | Responsibility | Technology |
|-----------|----------------|------------|
| nginx | Sole entry point; TLS terminator on 8443; serves WebUI; proxies `/api/` and `/otlp/`; IdP OIDC paths only; injects trace tag | nginx |
| step-ca | Own container; JWK provisioner; short-lived leaf certificates | step-ca |
| IdP (Rauthy) | Login page and tokens behind nginx; three users, two roles | Rauthy |
| Frontend | REST endpoint; input validation; SOAP send; reads per-user history and result | Spring Boot |
| Backend | SOAP endpoint `calculate(a, b, operator)`; computation; writes H2 and Artemis; dispatch seam | Spring Boot |
| H2 | Per-user calculation history in TCP server mode | H2 |
| Artemis | Message broker for the current result | ActiveMQ Artemis |
| OTel Collector | Receives authenticated OTLP via nginx; exports to `otel-tui` and `otel-mcp` | OpenTelemetry Collector |

### Architecture diagram

```text
browser -> nginx (HTTPS 8443) -> frontend (REST, authenticated session)
browser -> nginx -> IdP login page (only required OIDC paths exposed)
frontend -> backend (SOAP one-way + correlation ID, authenticated)
backend -> H2 + Artemis
frontend <- H2 (per-user history) + Artemis (current result)
frontend -> nginx -> browser
nginx -> OTel Collector (/otlp/, authenticated) -> otel-tui / otel-mcp
step-ca -> leaf certificates for nginx (renewal reloads nginx)
```

## 7. Technology stack

| Area | Technology | Version | Source |
|------|------------|---------|--------|
| Language | Java | 25 (LTS) | concept.md section 4 |
| Build | Maven Wrapper | 3.10.3 | ADR-007 |
| Framework | Spring Boot | 4.2.0 | concept.md section 4 |
| Web services | Spring Web Services | 5.1.0 | concept.md section 4 |
| Message broker | ActiveMQ Artemis | 2.57.0 | concept.md section 4 |
| Database | H2 | 2.5.252 | concept.md section 4 |
| Containers | podman + podman compose | 6.2.1 | concept.md section 4 |
| Observability | OTel Collector, otel-tui, otel-mcp | latest | concept.md section 4 |
| Unit tests | JUnit 5 | 5 | concept.md section 4 |
| E2E tests | Robot Framework + Browser Library + RESTinstance | latest | concept.md section 4 |
| CI | GitHub Actions | latest | concept.md section 4 |

## 8. Data and interfaces

- **Data source:** H2 stores every calculation with its owner (token
  subject). Display is per user (`user1`/`user2`: own newest 10;
  `admin` view per
  [PDR-001](pdr/PDR-001-multi-user-roles-and-per-user-history.md));
  retention keeps the newest 10 for `user1`/`user2` and all `admin`
  entries.
- **Internal interfaces:** REST between WebUI and frontend; SOAP one-way
  between frontend and backend; JMS request-reply with correlation ID
  between frontend and Artemis.
- **External systems:** OTel Collector exporting to `otel-tui` and
  `otel-mcp` on the host.

## 9. Security

- Authenticated multi-user operation since M4: three users (`admin`,
  `user1`, `user2`), two roles (`admin`, `user`); sign-in on the IdP
  login page, per-user history with server-side owner checks.
- HTTPS entry on port 8443 via nginx and the local step-ca; the IdP
  runs behind nginx with only the required OIDC paths exposed.
- Credentials are used for H2 and Artemis; operator values live only in
  the unversioned `.operator-env`, IdP/step-ca secrets only in the
  unversioned `secrets/` tree. Only variable names were documented; the
  operator-environment README was removed in Restart v2.
- nginx is the only entry point; frontend and other services are not
  directly reachable. Actuator `health` answers status-only on internal
  management ports (FR-40 interpretation in [SPECS.md](SPECS.md)).
- Content-Security-Policy is shipped with the page.
- Sensitive values only in local configuration, never in the repository.

## 10. Quality assurance

- **Linting/format:** markdownlint for Markdown; project hooks (see
  `AGENTS.md`).
- **Tests:** JUnit 5 plus AssertJ for unit tests; integration tests for
  SOAP and queue; Robot Framework E2E against a fresh compose stack;
  observability tests via MCP.
- **Reviews:** pull request is mandatory (see `AGENTS.md`).

## 11. Milestones

- **M0 — Infrastructure, tools, backlog, spec and concept:** done
  (epic TASK-10).
- **M1 — Development:** done.
- **M2 — Demo:** done.
- **M3 — Backend router for per-operation microservices:** done.
- **M4 — Authentication and authorization:** done (epic TASK-34,
  2026-12-15).
- **M5 — Human acceptance:** done (Backlog 32/32).
- **M6 — Replace SOAP with gRPC:** cancelled and superseded by Restart v2
  (human decision 2026-12-28, recorded in TASK-155). TASK-134 to TASK-138
  are closed as superseded without execution; the ADR
  `docs/adr/ADR-016-replace-soap-with-grpc.md` is missing and gRPC is to
  be re-planned later, so M6 is not kept as an active old milestone.
- **M7 — Restart v2: reset and rebuild from documentation:** in progress
  since 2026-12-28 (epic TASK-156).

M0–M5 describe completed prior milestones. M6 is cancelled and superseded
by Restart v2 and is not an active milestone; its tasks TASK-134 to
TASK-138 were closed without execution. M7 tracks the reset and rebuild
from the retained documentation.

## 12. Risks and assumptions

| Risk | Impact | Mitigation |
|------|--------|------------|
| `scratch` + `jlink` feasibility unknown | Blocks container hardening | Spike in M0 with pass/fail criteria; owner `warden` |
| H2 TCP mode as shared service | Coupling between services | Dedicated compose service with own credentials |
| Concurrent use by several users | Cross-user disclosure or mixing | Per-user history with server-side owner checks; correlation-ID isolation |
| `/otlp/` entry | Telemetry flooding with a captured browser token | Authenticated OTLP entry with its own audience; nginx rate bound on `/otlp/` |
| Tooling gaps in skills | Workflow friction | Document and adapt as needed |

### Assumptions

- Local JDK 25 and Maven are already installed; no further global installs.
- The concept was approved by the human on 2026-12-11.
- The GitHub repository exists at
  `https://github.com/mc-chaos/Verteilter-Taschenrechner-Java`.

## 13. Open questions

- [ ] None open.

## 14. References

- `README.md` — entry point and setup
- `AGENTS.md` — project rules and workflow
- `docs/concept.md` — approved concept
- `docs/adr/README.md` — architecture decision records
- `docs/` — further documentation

## 15. Change history

| Date | Version | Change | Author |
|------|---------|--------|--------|
| 2026-12-11 | v0.1.0 | Initial document | `mc-chaos` |
