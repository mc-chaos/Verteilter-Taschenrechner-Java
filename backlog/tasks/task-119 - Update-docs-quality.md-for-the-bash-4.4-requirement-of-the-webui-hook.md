---
id: TASK-119
title: Update docs/quality.md for the bash 4.4 requirement of the webui hook
status: Done
assignee: []
created_date: '2026-12-17 20:28'
updated_date: '2026-12-18 07:47'
labels:
  - m4
dependencies: []
ordinal: 234000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The warden raised the bash guard of .githooks/hooks/pre-commit/060-webui-js-tests to 4.4 because mapfile -d needs it (commit 5a4a803, TASK-106), but docs/quality.md:47-52 still claims the hook runs from bash 4.0. governance updates the table/paragraph so the documentation matches the hook (same wording as the 020-hygiene 4.4 entry).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-17 21:51
---
Parked (orchestrator): the change is only valid after TASK-118 merges. On origin/main, 060-webui-js-tests uses mapfile -t and requires only Bash 4.0; the mapfile -d version with the 4.4 guard exists only in the unmerged TASK-106/118 branches. Test and review gates both FAILed on that (F1) and docs/quality.md forbids documenting intentions instead of the confirmed state. Also TASK-118's doc gate touches the same paragraph (F4), so this task risks double work. The branch M4/task-119 (commit 2231e99) stays in place for a later rebase; do not merge it.
---

author: judge
created: 2026-12-18 07:34
---
Votum judge TASK-119: pass. Geprüfter Stand: Branch M4/task-119 HEAD 705d304, rebased auf M4/task-34-merge 9ba924e (ein Commit: 705d304, docs/quality.md). Kriterien aus der Beschreibung (die Task hat keine formalen AC): K1 060-webui-js-tests ist in der Bash-4.4-Gruppe genannt (docs/quality.md:48-49) PASS; K2 gemeinsame Formulierung mit 020-hygiene PASS; K3 keine veraltete 4.0-Aussage für 060 PASS; K4 Gruppierung sachlich korrekt (mapfile -d vs. mapfile -t) PASS; K5 Rebase/Basis korrekt (Reflog) PASS; K6 Checks auf vorgelegter Evidenz (bats 8/8, shellcheck Exit 0) PASS, nicht unabhängig wiederholt, da die Judge-Session keine Shell hatte. Frühere Findings F1 (falsche Basis) und F4 (Doppelarbeit mit TASK-118-Doku) geschlossen. Nicht blockierend: J1 Task ohne formale AC; H1 kein CHANGELOG-Eintrag nötig (reine Doku-Korrektur, Entscheidung Doku-Gate); H2 Diff-Dateiliste nur mittelbar belegt (keine Shell in der Session).
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
