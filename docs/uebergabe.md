# Handover / Checkpoint — Distributed Calculator

Date: 2026-12-12. Milestones M1 and M2 (demo) complete. This file is the
orchestrator's checkpoint at compact boundaries (see `AGENTS.md` section 0).

## State per task

- M0 (mostly closed): TASK-1..5, 7-9 Done; TASK-6 (agent config cleanup)
  still `To Do`, awaiting the human's explicit approval; epic TASK-10 `To Do`.
- M1 (Done): TASK-19 (skeleton), TASK-20 (walking skeleton), TASK-21
  (breadth/error cases), TASK-22 (hardening/proof), TASK-27 (LSP setup),
  TASK-28 (gate findings) Done.
- M2 (Done): TASK-30 (demo) Done and merged (`cc9c460`): `scripts/demo.sh`
  plus a README demo section.
- In progress: TASK-25 (English unification); TASK-23, TASK-24, TASK-26 Done.

## Recent `main` commits

- `700f801` — `main` HEAD (local).
- `cc9c460` — TASK-30 merge (M2 demo).
- `fe9b071` — TASK-22 merge.
- `ae97992` — TASK-21 merge.

## GitHub

Repository: https://github.com/mc-chaos/Verteilter-Taschenrechner-Java.
PRs #1-#4 merged.

## Running demo stack

Launched from `worktrees/m1-task-22-hardening`: 6 containers, single entry
`http://localhost:8080` (nginx). Worktrees still present:
`m1-task-22-hardening`, `m2-demo`; `m1-task-20-skeleton` could not be
removed (permission).

## Known deviations

- `/otlp/` unauthenticated (ADR-006, accepted demo risk).
- 100-digit operand limit.
- Demo credentials are environment-provided.

## Next steps

- M3: backend as a router for per-operator microservices.
- M0/TASK-6 decision pending human approval.
- Backlog titles/notes still partly German (TASK-25).

## Verification commands

- `./mvnw -B clean verify`
- `.venv/bin/robot --outputdir tmp/robot tests/e2e`
- `bash tests/observability/trace_propagation.sh`
- `bash scripts/demo.sh`
- `podman compose -f podman-compose.yml ps`