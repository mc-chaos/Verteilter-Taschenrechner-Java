# Handover / Checkpoint — Distributed Calculator

Date: 2026-12-12. Milestones M1, M2 and M3 complete. This file is the
orchestrator's checkpoint at compact boundaries (see `AGENTS.md` section 0).

## State per task

- M0 (mostly closed): TASK-1..5, 7-9 Done; TASK-6 (agent config cleanup)
  still `To Do`, awaiting the human's explicit approval; epic TASK-10 `To Do`.
- M1 (Done): TASK-19 (skeleton), TASK-20 (walking skeleton), TASK-21
  (breadth/error cases), TASK-22 (hardening/proof), TASK-27 (LSP setup),
  TASK-28 (gate findings) Done.
- M2 (Done): TASK-30 (demo) Done and merged (`cc9c460`): `scripts/demo.sh`
  plus a README demo section.
- M3 (Done): TASK-31 (microservices) Done and merged (`1716a27`): backend
  is a router to four operator services (add, sub, mul, div) on one shared
  image, internal HTTP/JSON with a 1 s timeout, SOAP/JMS contract unchanged,
  error-code parity, ADR-009. Stack on `http://localhost:8080` returns
  7+2=9, 7-2=5, 7*2=14, 7/2=3.
- In progress: TASK-25 (English unification); TASK-23, TASK-24, TASK-26 Done.

## Recent `main` commits

- `6e4e1fd` — `main` HEAD (local).
- `1716a27` — TASK-31 merge (M3 microservices).
- `cc9c460` — TASK-30 merge (M2 demo).
- `fe9b071` — TASK-22 merge.
- `ae97992` — TASK-21 merge.

## GitHub

Repository:
<https://github.com/mc-chaos/Verteilter-Taschenrechner-Java> (PRs #1-#5
merged).

## Running demo stack

Launched from `worktrees/m1-task-22-hardening`: 6 containers, single entry
`http://localhost:8080` (nginx). Worktrees still present:
`m1-task-22-hardening`, `m3-microservices`; `m1-task-20-skeleton` could not
be removed (permission).

## Known deviations

- `/otlp/` unauthenticated (ADR-006, accepted demo risk).
- 100-digit operand limit.
- Demo credentials are environment-provided.
- Local dispatch fallback remains (removed in a final commit if desired).

## Next steps

- Close TASK-6 with the human.
- Finish the backlog language (TASK-25).
- Optional final cleanup: remove the local dispatch fallback.
- Keep the demo documentation current.

## Verification commands

- `./mvnw -B clean verify`
- `bash scripts/demo.sh`
- `bash tests/observability/trace_propagation.sh`
- `podman compose -f podman-compose.yml ps`

## M4-Checkpoint (TASK-34.8.1) — 2026-12-15

Stand: 2026-12-15. Dieser Abschnitt aktualisiert den M4-Stand;
die älteren Abschnitte oben bleiben erhalten.

### Zustand

- M4-Authentifizierung über Rauthy, step-ca und nginx ist
  implementiert.
- Devil- und Review-Gate haben B1 und M1-M11 gefunden. Alle
  Befunde sind behoben und als TASK-34.7.13 bis TASK-34.7.31 auf
  Done gesetzt.
- Test-Gate ist grün: 211 Maven-Tests, Robot-Dryrun 23/23,
  Security-Suite 19/19, shellcheck/markdownlint 0.

### mTLS (TASK-34.7.20)

Entscheidung des Menschen. Committet sind Zertifikats-Skript,
SSL-Bundle-Verdrahtung, nginx-Client-Proxy und Spring-Profile
(Commits `9742180`, `7158b63`, `5d19d5f`, `31d1985`,
`4665e44`). `.operator-env` ist vollständig; der abschließende
Stack-Lauf mit mTLS und Security-Suite läuft jetzt.

### Offene Punkte

- Stack-Lauf mit mTLS und Security-Suite abschließen.
- Danach Judge, Devil, Review und Doku für Story 34.7 erneut
  laufen lassen.
- Story 34.8 (Akzeptanz, E2E, Metriken, Retro) und TASK-34.8.1
  bearbeiten.
- Epic 34 schließen.
- GitHub: PR #42 (Secret Scanning) und #43 (Workflow-Paket)
  sind offen. Der CodeQL-Workflow wird zugunsten des Default
  Setup entfernt; Dependabot-PRs danach neu bewerten.

### Bekannte Fallstricke

- Der Security-Sentinel blockt Schreibvorgänge und Aufrufe mit
  bestimmten Inhalten; eine Ausnahme ist nur durch den Menschen
  möglich.
- Die installierte Hook-Kopie im Haupt-Checkout weicht beim
  Rollen-Scope ab; freigegebener Override:
  `AUTOHOOK_HOOKS_DIR`.
- Worktrees brauchen `origin/main` als Basis.
- `robot` liegt nur unter `tmp/m4browser/venv/bin`.

### Verifikation (M4)

Im Worktree ausführen:

- `./mvnw -o test`
- `bash tests/security/run.sh`
- `tmp/m4browser/venv/bin/robot --dryrun tests/e2e/m4`
