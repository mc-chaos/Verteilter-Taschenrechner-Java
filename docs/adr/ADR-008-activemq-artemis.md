# ADR-008: ActiveMQ Artemis

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-18`

## Status

`accepted`

## Context

The demo needs a JMS message broker for request-reply. ActiveMQ Classic is
the older line; Artemis is the active line with JMS 2.0 support.

## Decision

Use ActiveMQ Artemis 2.57.0. It is the active line, supports JMS 2.0
and is embeddable in tests.

## Consequences

- Positive: active maintenance; JMS 2.0; embeddable for integration tests.
- Negative: different configuration model than Classic.
- Risks: migration knowledge from Classic does not transfer directly;
  Artemis credentials must be managed via environment or untracked local
  config and never committed.

## Alternatives

- ActiveMQ Classic — rejected, legacy line, still maintained but less
  active.
- Kafka or RabbitMQ — rejected, not JMS-native and a different
  operational model.

## References

- concept.md sections 4 and 11
