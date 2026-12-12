# Handover / Checkpoint — Distributed Calculator

Date: 2026-12-12. Milestone M1 complete. This file is the orchestrator's
checkpoint at compact boundaries (see `AGENTS.md` section 0).

## State per task

- M0 (mostly closed): TASK-1..5, 7-9 Done; TASK-6 (agent config cleanup)
  still `To Do`, awaiting the human's explicit approval; epic TASK-10 `To Do`.
- M1 (Done): TASK-19 (skeleton), TASK-20 (walking skeleton), TASK-21
  (breadth/error cases), TASK-22 (hardening/proof), TASK-27 (LSP setup),
  TASK-28 (gate findings) Done.
- In progress: TASK-25 (English unification); TASK-23, TASK-24, TASK-26 Done.

## Recent `main` commits

- `1efc31a` — GitHub sync
- `fe9b071` — TASK-22 merge
- `ae97992` — TASK-21 merge
- `e7de8a9` — TASK-20 merge

## GitHub

Repository: https://github.com/mc-chaos/Verteilter-Taschenrechner-Java.
PRs #1-#3 merged.

## Running demo stack

Launched from `worktrees/m1-task-22-hardening`: 6 containers, single entry
`http://localhost:8080` (nginx). Worktree `worktrees/m1-task-20-skeleton`
could not be removed (permission) — still present.

## Known deviations

- `/otlp/` unauthenticated (ADR-006, accepted demo risk).
- Operand limit and demo credentials are environment-provided.

## Next steps

- M2 demo, then M3 microservices (backend as a router).
- M0/TASK-6 decision pending human approval.
- Remaining backlog titles/notes still in German (TASK-25).

## Verification commands

- `./mvnw -B clean verify`
- `.venv/bin/robot --outputdir tmp/robot tests/e2e`
- `bash tests/observability/trace_propagation.sh`
- `podman compose -f podman-compose.yml ps`