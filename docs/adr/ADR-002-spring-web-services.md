# ADR-002: Spring Web Services with a hand-maintained WSDL

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-12`

## Status

`accepted`

## Context

The frontend and backend communicate over SOAP. The contract must stay
stable when the backend becomes a router for per-operator microservices in
M3. Generating the contract from code would couple it to the
implementation.

## Decision

Use Spring Web Services 5.1.0 with a hand-maintained WSDL (contract
first).

## Consequences

- Positive: stable contract independent of implementation; supports the M3
  router change without rework.
- Negative: manual WSDL maintenance; more boilerplate than code-first.
- Risks: WSDL drift if not kept in sync with implementation.

## Alternatives

- Apache CXF — rejected, code-first bias and heavier stack.
- REST instead of SOAP — rejected, SOAP is a stated requirement.

## References

- concept.md sections 2 and 18
