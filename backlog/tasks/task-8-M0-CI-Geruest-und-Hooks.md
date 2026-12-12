---
id: TASK-8
title: 'M0: CI scaffolding and hooks'
status: Done
assignee:
  - warden
created_date: '2026-12-11 13:50'
updated_date: '2026-12-12 02:54'
labels: []
milestone: m-0
dependencies: []
references:
  - docs/quality.md
type: chore
ordinal: 8000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Set up/check the CI scaffolding and local hooks.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 GitHub-Actions-Workflow als Gerüst für Maven Build und Test existiert
- [x] #2 Git-Hooks sind installiert (bash .githooks/autohook.sh install)
- [x] #3 scripts/doctor.sh ist ausgeführt und Ergebnis ist festgehalten
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
GitHub-Actions-Gerüst, Hooks installieren, doctor.sh ausführen
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-11 15:44
---
doctor.sh: 18 ok, 0 Warnungen, 0 Fehler, 0 nicht anwendbar. Hooks installed: yes. CI skeleton: .github/workflows/ci.yml (build guarded until pom.xml exists).
---

author: judge
created: 2026-12-11 15:46
---
Judge: pass. Alle drei Abnahmekriterien geprüft und nachgewiesen (CI-Gerüst, Hooks installiert, doctor.sh 18 ok/0/0). Vote: review/judge/TASK-8.md
---

author: warden
created: 2026-12-11 15:49
---
Devil fixes applied: role-write-scope path handling + .github/ in warden; ci cache removed; doctor hook check strengthened. AC#1 (CI run) cannot be proven without a remote; local YAML validation is the evidence until the repo exists.
---

author: warden
created: 2026-12-11 15:53
---
Moved role-write-scope to commit-msg/020-role-write-scope; self-test: missing Role exits 1, valid Role exits 0. Created .yamllint (extends default, line-length 120). Stale refs remain in AGENTS.md/docs/quality.md (out of warden scope).
---
<!-- COMMENTS:END -->
