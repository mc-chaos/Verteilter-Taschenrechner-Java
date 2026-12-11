# ADR-001: H2 instead of Apache HBase

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-11`

## Status

`accepted`

## Context

The demo needs a database to store calculation history. Apache HBase was
considered, but it has no documented Java 25 support, no official container
image and no stated minimum RAM. For a local single-user demo this is too
heavy and risky.

## Decision

Use H2 in TCP server mode as a dedicated compose service with its own
credentials.

## Consequences

- Positive: runs as its own compose service in TCP server mode; a single
  lightweight Java process without HDFS or a ZooKeeper cluster; fast and
  trivial local setup.
- Negative: not representative of a large-scale store; history is
  single-node.
- Risks: H2 TCP mode is a shared service; credentials must be managed.

## Alternatives

- Apache HBase — rejected, no documented Java 25 support, no official
  image, unclear RAM needs.
- PostgreSQL — rejected, heavier than needed for a demo.

## References

- concept.md section 4
 and 10
