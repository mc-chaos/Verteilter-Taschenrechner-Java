---
id: TASK-34.8
title: '[story] M4 acceptance with E2E proof and metrics and retro'
status: Done
assignee: []
created_date: '2026-12-12 15:38'
updated_date: '2026-12-19 09:21'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
parent_task_id: TASK-34
type: task
ordinal: 42000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the acceptance of M4 against its acceptance criteria.

Content: evidence per acceptance criterion, an E2E run with UI login and API token, the milestone metrics and the retro for M4.

Facts:
- E2E is both: login in the browser and API tests with a token.
- Evidence lives in the task and long proofs under docs/nachweise/.
- Cleanup of worktrees and old branches and milestone closures is explicitly not part of this milestone; another session handles it.
- The human approved the start of M4 although M1 through M3 are formally still active (exception from the milestone order); this stays recorded in the epic.

No assignee: the acceptance spans several roles (test evidence and documentation) and is not assigned to one write area.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every M4 acceptance criterion is checked with evidence linked in the task
- [x] #2 An E2E run proves browser login and API access with a token
- [x] #3 Milestone metrics are captured
- [x] #4 A retro for M4 is recorded
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 18:38
---
Review finding from story 34.1: F8 Low (certificate expiry assertion in browser tests). Full text in TASK-34.1.
---

author: documenter
created: 2026-12-15 15:09
---
E2E-Nachweis (Browser-Login und API-Zugriff mit Token) dokumentiert in docs/nachweise/TASK-34.8.md Abschnitt 3.
---

author: documenter
created: 2026-12-15 15:09
---
Metriken und Retro dokumentiert: docs/nachweise/TASK-34.8-metriken.md, docs/nachweise/TASK-34.8-retro.md; Akzeptanzprotokoll docs/nachweise/TASK-34.8.md.
---

author: governance
created: 2026-12-15 16:00
---
AC3: Metrikfelder als nicht erhoben akzeptiert (Mensch-Entscheidung, TASK-79); belegte Zahlen in docs/nachweise/TASK-34.8-metriken.md.
---

author: judge
created: 2026-12-15 16:02
---
Judge-Gate TASK-34.8 (Worktree worktrees/M4/task-34-authentication, HEAD 0370dd8): CONDITIONAL (fail-mit-Auflagen)

Kurzantwort zur Reihenfolge: AC1 ist jetzt als Pruefung belegt, als erfuelltes Epic-Kriterium 6 aber nicht belegbar. Das Epic darf nicht zuerst geschlossen werden (Zirkelschluss: Epic-AC6 umfasst Story 34.8 selbst). Reihenfolge: Auflagen J1-J2 erfuellen, dann AC1 abhaken und TASK-34.8 auf Done setzen, erst danach Epic-AC6 separat belegen und das Epic schliessen.

Belegt:
- AC1 (Pruefung): docs/nachweise/TASK-34.8.md:42-49 prueft alle sechs Epic-Kriterien (1-5 belegt, 6 offen); :87-94 haelt Nr. 1 selbst offen. Die Pruefung liegt vor, die Erfuellungsaussage fuer AC6 nicht.
- AC2 [x] (backlog/tasks/task-34.8-...md:38): TASK-34.8.md:63-75 (UI 1/1, Transport 3/3, Security 19/19, API-2/API-6 mit 401).
- AC3 [x] (:39): via Mensch-Entscheidung TASK-79 Done (task-79:4, :26 nicht erhoben akzeptiert); belegte Zahlen TASK-34.8-metriken.md:16-24 (224, 19/19, 3/3, 1/1, mTLS 5/5).
- AC4 [x] (:40): docs/nachweise/TASK-34.8-retro.md:12-55.
- Doku im selben Task: Commit a201209 (3 Nachweisdateien + CHANGELOG/index); keine TODO/FIXME-Treffer in docs/nachweise/TASK-34.8*.md, services/webui, frontend/src, backend/src, tests/e2e, tests/security (git grep leer). Keine frueheren Judge-Auflagen in TASK-34.8-Kommentaren (:45-68 nur documenter/governance).
- Stories 34.1-34.7: je backlog task view Done; 34.7 zusaetzlich Gates gruen (task-34.7:247). Damit ist TASK-34.8.md:51-56 (34.7-Gates ausstehend, kein Story-Nachweis) ueberholt. Epic TASK-34:4 noch To Do, :38-43 alle ACs offen, AC6:43 alle acht Stories.

Auflagen (einzeln pruefbar):
- J1 Nachweis aktualisieren: In docs/nachweise/TASK-34.8.md (Abschnitte 2/4/5 oder datierter Nachtrag) den aktuellen Stand je Story 34.1-34.7 (Done) und die TASK-79-Entscheidung zu AC3 nachtragen und die Reihenfolge nach obigem Absatz festhalten; die Zeilen 49-56/87-94 nicht unkorrigiert als aktuellen Stand stehen lassen. Siegel: geaenderte Zeilen nennen Story-IDs mit Status.
- J2 Subtask klaeren: TASK-34.8.1 ist To Do mit AC1/AC3 offen (task-34.8.1:4,27,29); Story-DoD verlangt alle zugeordneten Tasks complete (docs/task-management.md:156-157). Siegel: TASK-34.8.1 Done mit allen ACs [x] und Belegen, oder Kommentar in TASK-34.8 mit benannter Backlog-/Mensch-Entscheidung, dass 34.8.1 erst nach dem Merge folgt und den Story-Abschluss nicht blockiert.
- J3 Sequenz nach J1+J2: AC1 per --check-ac 1 abhaken, TASK-34.8 durch die Lane auf Done setzen, erst danach Epic-ACs 1-6 in eigenem Schritt belegen und TASK-34 schliessen. Siegel: backlog task view TASK-34.8 zeigt AC1 [x]; kein Done-Status des Epics vor Done von TASK-34.8.

Keine Code-/Testaenderung, keine Statusaenderung durch den Judge. AC1 wird in diesem Votum nicht abgehakt.
---

author: governance
created: 2026-12-15 16:07
---
AC1: Akzeptanzprotokoll mit Nachtrag zum finalen Stand (3b78b98), alle M4-Stories 34.1 bis 34.8 und Übergabe 34.8.1 abgeschlossen.
---

author: Mensch
created: 2026-12-19 09:21
---
T34.8: akzeptiert (Mensch, 2026-12-19) - die verbleibenden Punkte (Nachmessung der M4-Metriken) sind damit akzeptiert.
---
<!-- COMMENTS:END -->
