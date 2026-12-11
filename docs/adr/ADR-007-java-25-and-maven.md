# ADR-007: Java 25 LTS and Maven

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-17`

## Status

`accepted`

## Context

The project needs a Java version and a build tool. Java 21 is the previous
LTS; Java 25 is the latest LTS. Gradle is an alternative build tool.

## Decision

Use Java 25 LTS with Maven and the Maven Wrapper 3.10.3. No global
installs; the wrapper ships with the repository.

## Consequences

- Positive: latest LTS features; reproducible builds via wrapper.
- Negative: fewer third-party libraries tested on Java 25 yet.
- Risks: compatibility issues with older dependencies.

## Alternatives

- Java 21 LTS — rejected, broader plugin support but older LTS.
- Gradle instead of Maven — rejected, Maven is the stated requirement.

## References

- concept.md sections 2 and 4
