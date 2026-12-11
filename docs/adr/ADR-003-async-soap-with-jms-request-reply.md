# ADR-003: Async SOAP with JMS request-reply

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-13`

## Status

`accepted`

## Context

The REST call must return immediately while the calculation runs
asynchronously. SOAP request/response would block the caller; two reply
paths would split the result handling. A single correlation ID must isolate
concurrent tabs and double submits.

## Decision

Use one-way SOAP from frontend to backend plus JMS request-reply with a
correlation ID. The reply consumer is per request (or uses a JMS selector
on the correlation ID), armed before the send and removed after success or
timeout. It waits 4 s for the reply, below the 5 s client poll timeout.
The page polls every 500 ms. A timed-out poll does not silently discard a
late reply.

## Consequences

- Positive: immediate REST response; definite UI state; isolated requests.
- Negative: polling adds latency; consumer lifecycle management required.
- Risks: late replies must be handled; dead-letter queue for undeliverable
  replies.

## Alternatives

- SOAP request/response — rejected, blocks the caller.
- Two reply paths — rejected, splits result handling.

## References

- concept.md sections 2, 3 and 14 (D2, SK-F5, SK-F6)
