# Verteilter-Taschenrechner-Java — Project Overview

[README](../README.md) → [docs/index.md](index.md) → **PROJECT.md**

## 1. Short description

Distributed Calculator: a browser UI, two Spring Boot services, a database
and a message queue, computing whole-number arithmetic distributively.

| Field | Value |
|-------|-------|
| Project name | `Verteilter-Taschenrechner-Java` |
| Product name | Distributed Calculator |
| Status | active (concept approved by the human on 2026-12-11) |
| Owner | `mc-chaos` |
| Repository | `https://github.com/mc-chaos/Verteilter-Taschenrechner-Java` (planned, not yet created) |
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

- Multi-user support.
- Authentication or authorization.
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

### Out of scope

- Authentication and authorization.
- Multi-user or per-client reply queues.
- Production-grade persistence.
- Per-operator microservices before M3.

## 5. Stakeholders and roles

| Role | Name | Responsibility |
|------|------|----------------|
| Owner / developer | `mc-chaos` | Project owner and sole developer |
| Agent team | AI agent team | Implementation, review, documentation |

## 6. Architecture (overview)

nginx is the only entry point. It serves the static WebUI, proxies `/api/`
to the frontend and `/otlp/` to the OTel Collector, and injects a
server-generated trace tag into the initial HTML response. The frontend
exposes REST to the WebUI, validates input, sends the calculation one-way
over SOAP to the backend with a correlation ID, and reads history from H2
plus the current result from Artemis. The backend computes, writes to H2
and Artemis, and exposes a dispatch seam for M3.

### Components

| Component | Responsibility | Technology |
|-----------|----------------|------------|
| nginx | Single entry point; serves WebUI; proxies `/api/` and `/otlp/`; injects trace tag | nginx |
| Frontend | REST endpoint; input validation; SOAP send; reads history and result | Spring Boot |
| Backend | SOAP endpoint `calculate(a, b, operator)`; computation; writes H2 and Artemis; dispatch seam | Spring Boot |
| H2 | Calculation history in TCP server mode | H2 |
| Artemis | Message broker for the current result | ActiveMQ Artemis |
| OTel Collector | Receives OTLP via nginx; exports to `otel-tui` and `otel-mcp` | OpenTelemetry Collector |

### Architecture diagram

```text
browser -> nginx -> frontend (REST)
frontend -> backend (SOAP one-way + correlation ID)
backend -> H2 + Artemis
frontend <- H2 (last 10) + Artemis (current result)
frontend -> nginx -> browser
nginx -> OTel Collector (/otlp/) -> otel-tui / otel-mcp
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

- **Data source:** H2 stores every calculation; display uses
  `ORDER BY id DESC LIMIT 10`.
- **Internal interfaces:** REST between WebUI and frontend; SOAP one-way
  between frontend and backend; JMS request-reply with correlation ID
  between frontend and Artemis.
- **External systems:** OTel Collector exporting to `otel-tui` and
  `otel-mcp` on the host.

## 9. Security

- No authentication or authorization by design; single user only.
- Credentials are used for H2 and Artemis.
- nginx is the only entry point; frontend and other services are not
  directly reachable.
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

| ID | Milestone | Target date | Status |
|----|-----------|-------------|--------|
| M0 | Infrastructure, tools, backlog, spec, concept | none | active |
| M1 | Development | none | planned |
| M2 | Demo | none | planned |
| M3 | Backend as router for per-operation microservices | none | planned |

## 12. Risks and assumptions

| Risk | Impact | Mitigation |
|------|--------|------------|
| `scratch` + `jlink` feasibility unknown | Blocks container hardening | Spike in M0 with pass/fail criteria; owner `warden` |
| H2 TCP mode as shared service | Coupling between services | Dedicated compose service with own credentials |
| Single-user assumption | No concurrency isolation | Per-client reply queues precondition for multi-user |
| No remote repository yet | No GitHub upload until M0 | Create repository after M0 |
| `/otlp/` unauthenticated | Trace flooding possible | Accepted risk for a local single-user demo |
| Tooling gaps in skills | Workflow friction | Document and adapt as needed |

### Assumptions

- Local JDK 25 and Maven are already installed; no further global installs.
- The human approves the concept before development starts.
- The GitHub repository is created after M0.

## 13. Open questions

- [ ] None blocking. The GitHub repository is created after M0.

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
