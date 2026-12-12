# ADR-009: Internal protocol between router and operator services over HTTP/JSON

## Date and author

- **Date:** 2026-12-12
- **Author:** mc-chaos

## Task ID

`TASK-31`

## Status

`accepted`

## Context

In M3 the backend becomes a router for four stateless per-operator
microservices. A protocol is needed for the internal hop between the
router and an operator service. The external contract (SOAP over JMS) is
untouched, so the choice only concerns the internal call.

## Decision

Use plain HTTP/JSON: `POST /calculate` with a JSON body `{a, b,
operator}` and a JSON response `{result, errorCode}`. The call is bounded
by a 1 s connect and read timeout, staying below the 4 s JMS reply
budget. Transport failures and unparseable bodies become
`SERVICE_UNAVAILABLE`.

## Consequences

- Positive: simple, stateless, easy to test and observe; reuses the
  existing REST/Web stack; no broker coupling between router and
  operators.
- Negative: no built-in reliability or delivery guarantees; failures
  surface as `SERVICE_UNAVAILABLE`.
- Risks: timeout budget must be kept below the JMS reply timeout; an
  operator outage delays the reply up to 2 s.

## Alternatives

- SOAP between router and operators — rejected, reuses the heavy contract
  and JAXB stack for an internal call with no interoperability need.
- JMS request-reply between router and operators — rejected, adds a second
  broker hop and correlation handling on top of the existing JMS path.
- gRPC — rejected, extra tooling and code generation for a trivial
  request/response with no streaming need.

## References

- ADR-003 (async SOAP with JMS request-reply)
- ADR-005 (dispatch seam for M3)
- docs/architecture.md (M3 microservices view)
