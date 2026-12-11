# ADR-005: Dispatch seam for M3

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-15`

## Status

`accepted`

## Context

In M3 the backend becomes a router for per-operator microservices. If the
backend hard-codes the calculation, M3 requires a rework. A seam now
avoids that.

## Decision

Introduce a `Calculator` interface with an allow-listed operator-to-
implementation map. Operator names and destinations are allow-listed; no
user input is interpolated into routing.

## Consequences

- Positive: M3 can replace local calculation by remote calls with minimal
  change.
- Negative: small indirection in M1 and M2.
- Risks: allow-list must be maintained as operators grow.

## Alternatives

- Hard-coded calculation now, rework in M3 — rejected, avoids later
  rework cost.
- Reflection-based routing — rejected, unsafe and hard to audit.

## References

- concept.md sections 3 and 14 (SK-F4, PA-F13)
