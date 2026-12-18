# Proof: TASK-20 Walking Skeleton (Milestone M1.2)

- **Task:** TASK-20
- **Milestone:** M1.2
- **Date:** 2026-12-11
- **Branch:** `M1/task-20-walking-skeleton`
- **Commits:** `695c9a3` (SOAP header fixes), `1014a55`/`f610201` (E2E
  tests), `cf5b656` (compose credentials), `355acb7` (OTLP endpoint),
  `b189a6f` (trace propagation)

## Test gate evidence

| Check | Result | Evidence |
| --- | --- | --- |
| `./mvnw clean verify` | exit 0, BUILD SUCCESS (contract, backend, frontend) | `tmp/validator/maven-verify.log` |
| `podman compose config` | exit 0 (artemis, backend, frontend, h2, otel-collector, webui) | `tmp/validator/compose-config.log` |
| Robot E2E | 4/4 passed, 0 failed | `tmp/validator/robot.log` |
| API spot check | `9/3` -> `3` with history entry | `tmp/validator/api-calculate.json`, `api-result-1.json`, `api-history.json` |

## End-to-end flow

1. `POST /api/calculate` -> `202` with `correlationId`.
2. Polling -> `200 {"status":"done","result":"42"}`.
3. History entry `6*7=42`.

## Trace propagation proof

One calculation, correlation id `ee0c7fac-b02b-4666-bb32-c785d10687f6`:

| Service | Span name | Trace id | Span id |
| --- | --- | --- | --- |
| frontend | `http post /api/calculate` | `df64d7382ec692b056e0b51beb7e6783` | `cef291899f56372b` |
| backend | `calculate` | `df64d7382ec692b056e0b51beb7e6783` | `3deaf58d5770295a` |

Same trace id, different span ids; correlation id present as an attribute on
both spans. Collector evidence: `tmp/validator/` (no collector export file
present in tmp; counts only).

## Known deviation

The nginx-injected `traceparent` uses a 32-hex span id instead of the W3C
16-hex form. `docs/SPECS.md` (FR-26, NFR-20) requires no specific format, so
this is not a defect.

## How to verify

```bash
./mvnw clean verify
podman compose config
.venv/bin/robot --outputdir tmp/robot tests/e2e
# POST /api/calculate with body {"a":"6","b":"7","operator":"mul"} -> 202 + correlationId
# GET /api/calculate/{correlationId} -> 200 {"status":"done","result":"42"}
```
