# ADR-006: Unauthenticated OTLP endpoint

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-16`

## Status

`superseded`

Superseded by ADR-014 from 2026-12-12: ADR-014 protects the
OTLP endpoint and replaces this decision.

## Context

The browser sends spans to `/otlp/`, proxied by nginx to the collector.
Adding authentication would complicate the demo and the observability
tests. Trace flooding is out of scope for a local single-user demo.

## Decision

Keep `/otlp/` unauthenticated as an accepted risk. nginx stays the only
entry point; no inbound collector port is published.

## Consequences

- Positive: simple demo; observability tests remain straightforward.
- Negative: open endpoint allows trace flooding if exposed.
- Risks: must not be exposed beyond localhost; accepted for demo only.

## Alternatives

- Authenticated OTLP — rejected for the demo scope.
- Disable observability — rejected, observability is a goal.

## References

- concept.md sections 9 and 14 (D1, PA-F1, PA-F16)
