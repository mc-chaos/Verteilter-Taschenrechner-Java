# ADR-004: Java services on scratch with jlink

## Date and author

- **Date:** 2026-12-11
- **Author:** mc-chaos

## Task ID

`TASK-14`

## Status

`accepted`

Accepted after the M0 spike (TASK-9) passed on 2026-12-11; evidence in
`docs/architecture.md` (section 'jlink spike').

## Context

Java services should run as small, hardened containers. A full JRE base
image is larger. `scratch` plus a jlink runtime is smaller but unproven
for this stack.

## Decision

Build Java services on `scratch` with a jlink runtime. Validate with a
spike in M0 owned by `warden`. Pass criteria: boots, serves HTTP, CA
certs work, timezone correct, `/tmp` writable, runs non-root. If the spike
fails, switching to a JRE base image is allowed and must be recorded in
this ADR. The module set includes `jdk.localedata` for German locales;
host `/lib64` and `/etc/crypto-policies` are copied into the image at
build time by `scripts/build-jlink-runtime.sh`.

## Consequences

- Positive: minimal image size; non-root; read-only rootfs.
- Negative: runtime must be assembled manually; risk of missing
  capabilities.
- Risks: spike may fail; fallback changes the container baseline.

## Alternatives

- JRE base image — allowed fallback if the spike fails.
- Distroless — not chosen; jlink keeps control over the runtime.

## References

- concept.md sections 10 and 15 (SK-F3, SK-F14)
