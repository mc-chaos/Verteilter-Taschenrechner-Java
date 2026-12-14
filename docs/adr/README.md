# Architecture Decision Records (ADR)

[README](../../README.md) → [docs/index.md](../index.md) →
[architecture.md](../architecture.md) → **adr/README.md**

This directory contains the Architecture Decision Records (ADRs) of the project.

## Purpose

ADRs document important architecture and technology decisions traceably:
context, decision, consequences and alternatives.

## Task obligation

An ADR never arises without a task. Once `backlog/` is initialized, every
ADR needs its **own task with the `[decision]` title prefix and CLI type
`task`** (see [task-management.md](../task-management.md)) that links the
record via `--doc`; the record names the task ID back. As long as there is
initialized backlog (pre-project), the task ID is omitted and the pull
request is the evidence. From project start the task obligation applies
without exception. See [Task management](../task-management.md) and
[Basic principles](../principles.md).

## Naming convention

```text
ADR-NNN-{{short-title}}.md
```

- `NNN` three digits, consecutive (ADR-001, ADR-002, ...).
- `{{short-title}}` in kebab-case.
- Only letters, digits and `-`.

## Status values

| Status | Meaning |
|--------|---------|
| `proposed` | proposal, not yet decided |
| `accepted` | accepted and valid |
| `rejected` | rejected |
| `deprecated` | outdated but still referenced |
| `superseded` | replaced by a newer ADR (reference to be given) |

## Template

Create a new ADR file using this template:

````markdown
# ADR-NNN: {{title}}

## Date and author

- **Date:** {{YYYY-MM-DD}}
- **Author:** {{name or role}}

## Task ID

`{{task-id}}`

## Status

`proposed`

## Context

{{why-is-a-decision-needed}}

## Decision

{{decision}}

## Consequences

- Positive: {{positive-consequences}}
- Negative: {{negative-consequences}}
- Risks: {{risks}}

## Alternatives

- {{alternative}} — rejected, because {{reason}}

## References

- {{references}}
````

## Index

| ADR | Title | Status |
|-----|-------|--------|
| [ADR-001](ADR-001-h2-instead-of-hbase.md) | H2 instead of Apache HBase | accepted |
| [ADR-002](ADR-002-spring-web-services.md) | Spring Web Services with a hand-maintained WSDL | accepted |
| [ADR-003](ADR-003-async-soap-with-jms-request-reply.md) | Async SOAP with JMS request-reply | accepted |
| [ADR-004](ADR-004-scratch-with-jlink.md) | Java services on scratch with jlink | accepted |
| [ADR-005](ADR-005-dispatch-seam-for-m3.md) | Dispatch seam for M3 | accepted |
| [ADR-006](ADR-006-unauthenticated-otlp-endpoint.md) | Unauthenticated OTLP endpoint | superseded by ADR-014 |
| [ADR-007](ADR-007-java-25-and-maven.md) | Java 25 LTS and Maven | accepted |
| [ADR-008](ADR-008-activemq-artemis.md) | ActiveMQ Artemis | accepted |
| [ADR-009](ADR-009-internal-protocol-http-json.md) | Internal protocol router/operator over HTTP/JSON | accepted |
| [ADR-010](ADR-010-rauthy-as-identity-provider.md) | Rauthy as identity provider (2026-12-12, TASK-34.4.1) | accepted |
| [ADR-011](ADR-011-step-ca-tls-termination.md) | TLS termination with step-ca (2026-12-12, TASK-34.4.2) | accepted |
| [ADR-012](ADR-012-token-propagation-service-to-service.md) | Token propagation service-to-service (2026-12-12, TASK-34.4.3) | accepted |
| [ADR-013](ADR-013-session-storage.md) | Session storage (2026-12-12, TASK-34.4.4) | accepted |
| [ADR-014](ADR-014-authenticated-otlp-endpoint.md) | Authenticated OTLP endpoint (2026-12-12, TASK-34.4.5) | accepted |
| [ADR-015](ADR-015-mtls-between-services.md) | Mutual TLS between services (2026-12-14, TASK-34.7.20) | accepted |

## Process

1. Create feature branch (see [AGENTS.md](../../AGENTS.md)).
2. Create new ADR file from the template.
3. Name the task ID of the triggering task in the record file. The task has
   the `[decision]` title prefix, CLI type `task`, and links the file via
   `--doc` (see [task-management.md](../task-management.md)).
4. Enter it here in the index and, if applicable, link it in
   [architecture.md](../architecture.md).
5. Open and merge pull request.
