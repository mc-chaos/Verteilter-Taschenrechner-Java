# Votum: judge — TASK-8

- **Task-ID:** `TASK-8`
- **Gate:** `judge`
- **Prüfer (Rolle oder Agent):** judge
- **Datum:** `2026-12-11`
- **Votum:** `pass`

## Befunde

Geprüfter Stand: Worktree `worktrees/m0-task-8-ci`, Branch
`M0/task-8-ci`; `git status --porcelain` zeigt nur `?? .github/`
(die gelieferte `ci.yml`, noch uncommittet). Keine Auflagen aus
früheren Gates offen (Task trägt vor diesem Votum nur den
Warden-Kommentar `#1`; keine früheren Gate-Voten zu TASK-8);
keine neuen `TODO`-Kommentare (`grep -rn TODO .github/` ohne
Treffer). Vom Prüfer nachgeprüft: `bash scripts/doctor.sh`
Exit 0 mit „18 ok, 0 Warnungen, 0 Fehler, 0 nicht anwendbar“,
`yamllint .github/workflows/ci.yml` Exit 0, YAML-Parse
(`yaml.safe_load`) Exit 0 mit „YAML parse ok“.

- **#1 GitHub-Actions-Workflow als Gerüst für Maven Build und
  Test existiert: erfüllt.** `.github/workflows/ci.yml:3-6`
  triggert auf `push` (alle Branches) und `pull_request`;
  `:15-20` richtet Java 25 (Temurin) mit Maven-Cache ein;
  `:22-28` führt `./mvnw -B --no-transfer-progress verify`
  nur aus, wenn `pom.xml` existiert, sonst Skip-Hinweis
  („no pom.xml yet - build skipped (M1)“).
- **#2 Git-Hooks sind installiert
  (`bash .githooks/autohook.sh install`): erfüllt.**
  `ls -l` auf den gemeinsamen Hook-Ordner zeigt Symlinks
  `pre-commit`, `pre-push` und `commit-msg`
  → `../../.githooks/autohook.sh`;
  `git config --get core.hooksPath` endet mit Exit 1
  (nicht gesetzt/leer). `doctor.sh` bestätigt die drei
  Hook-Typen, ihre Verweise auf `autohook.sh` und die
  Ausführbarkeit aller Hook-Skripte jeweils mit `[ok]`.
- **#3 `scripts/doctor.sh` ist ausgeführt und Ergebnis
  festgehalten: erfüllt.** Nachprüfung im Worktree:
  Exit 0, Ergebniszeile „18 ok, 0 Warnungen, 0 Fehler,
  0 nicht anwendbar“; festgehalten im Backlog-Task als
  Warden-Kommentar `#1` vom 2026-12-11 („doctor.sh: 18 ok,
  0 Warnungen, 0 Fehler, 0 nicht anwendbar. Hooks installed:
  yes. CI skeleton: .github/workflows/ci.yml …“), alle drei
  Abnahmekriterien im Task abgehakt.
- **Dokumentation im selben Task: erfüllt.** Die drei
  Kriterien verlangen kein separates Doku-Artefakt; das
  nachzuweisende `doctor.sh`-Ergebnis ist im Task festgehalten
  (s. o. #3), die CI-Datei ist selbst das Deliverable.

Nur Vollständigkeit und Konsistenz geprüft, nicht Stil oder
Architektur.

Hinweis ohne Auflage: Die in der Judge-Skill referenzierte
Vorlage `docs/templates/votum.md` existiert im Projekt nicht;
das Format folgt den vorhandenen Voten in `review/judge/`
(z. B. `review/judge/TASK-7.md:1-7`). Ablageort
`review/judge/` folgt `docs/workflow.md:255,261-262`.

## Auflagen

- [ ] keine
