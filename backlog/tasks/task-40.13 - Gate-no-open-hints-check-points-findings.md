---
id: TASK-40.13
title: 'Gate: no open hints / check points / findings'
status: Done
assignee:
  - judge
created_date: '2026-12-13 11:51'
updated_date: '2026-12-19 14:34'
labels: []
milestone: m-5
dependencies:
  - TASK-40.4
  - TASK-40.6
  - TASK-40.7
  - TASK-40.9
  - TASK-40.10
  - TASK-40.11
  - TASK-40.12
parent_task_id: TASK-40
type: task
ordinal: 88000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The acceptance requires that no open hint / check point / finding remains in the backlog or in the documents.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 All open findings / hints / check points in the backlog and in the documents are closed or explicitly accepted by the human
- [x] #2 The gate verdict is recorded as a comment in this task
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 01:44
---
Judge-Gate (2026-12-19): Votum fail-mit-Auflagen. Volles Votum: review/judge/TASK-40.13.md (docs/nachweise/ gehoert governance). Befunde: F1 TASK-40.2 offene Gate-Auflagen (AC3/AC4, review/judge/TASK-40.2.md); F2 TASK-40.1/TASK-40.5 offen ohne Beziehung zu diesem Gate; F3 offene Punkte in Dokumenten ohne Abschluss/Akzeptanz (uebergabe.md, TASK-34.8-Nachweise, uebergabe-m4.md, SPECS.md Abschnitt 10, concept.md, concept-authentication.md; Widerspruch uebergabe.md:153 vs PROJECT.md:184); F4 TASK-55, 47, 48, 42.1 offen; F5 Hinweis fehlende Vorlage docs/templates/votum.md. AC1 nicht erfuellt, AC2 mit diesem Kommentar erfuellt. Auflagen: (1) TASK-40.2 AC3/AC4 per Laufzeitnachweis schliessen oder vom Menschen akzeptieren; (2) TASK-40.1/40.5 ACs schliessen oder akzeptieren; (3) jeden offenen Punkt der genannten Dokumentabschnitte schliessen oder als akzeptiert markieren, inkl. Widerspruch 34-Epic; (4) TASK-55 entscheiden, 47/48 AC2/AC3 schliessen, 42.1 schliessen; (5) Offenheit von TASK-40.14/40.15 vor einem PASS ausdruecklich akzeptieren, falls nicht durch 40.14 geschlossen.
---

author: orchestrator
created: 2026-12-19 03:00
---
Judge Re-Run (2026-12-19): Votum fail-mit-Auflagen. Volles Votum: review/judge/TASK-40.13-rerun.md. Seit dem ersten Votum geschlossen: TASK-40.1/40.5/47/48, Doku-Dispositionen (#103/#106/#107), TASK-34-Epic-Widerspruch aufgeloest. Befunde: F1 TASK-40.2 AC3/AC4 offen (otel-tui nicht installiert, keine Akzeptanz); F2 offene Dokumentpunkte mit Owner statt Abschluss/Akzeptanz (uebergabe-m4.md 34.3-F6, TASK-34.8-Nachweise Punkte 3-5, Metriken 2-3, Retro 4); F3 TASK-55 offen (2 Mensch-Entscheidungen); F4 TASK-42.1 AC2 braucht die Host-Config-Freigabe; F5 Hinweis uebergabe.md:127 widerspricht dem Backlog (TASK-68..78 sind Done); F6 Hinweis TASK-34.8.md:87-92 widerspricht den Dispositionen. Auflagen: (1) TASK-40.2 AC3/AC4 per Laufzeitnachweis schliessen oder akzeptieren; (2) die genannten Dokumentpunkte schliessen oder als akzeptiert markieren; (3) uebergabe.md:127 und TASK-34.8.md:87-92 angleichen; (4) TASK-55 entscheiden; (5) TASK-42.1 AC2 mit Freigabe umsetzen; (6) Offenheit von TASK-40.14/40.15 ggf. akzeptieren.
---

author: judge
created: 2026-12-19 12:20
---
Judge-Re-Run 2 (2026-12-19): fail-mit-Auflagen. Votum: review/judge/TASK-40.13-rerun2.md. Geschlossen: F1 (TASK-40.2 Laufzeit-/Neustartnachweis), F4 (TASK-42.1, PR #111), F5/F6 (Doku-Widersprüche, PR #108). Offen: F2 (TASK-34.8-Doku führt Punkte weiter als offen), F3 (TASK-55 ACs nicht abgehakt, SPECS.md/uebergabe-m4.md nennen es weiter offen), F7 (Orchestrator darf in der Host-Config weiter git worktree/merge/branch - Widerspruch zu AGENTS.md Abschnitt 0), F8 (TASK-34.8.md:49-56 behauptet Epic-Kriterium 6 offen, obwohl TASK-34 Done ist), F9 (TASK-40.15 offen ohne Akzeptanz dieser Offenheit). F10 vermerkt: TASK-40.14 Done ohne Council-Votum (Abnahme des Menschen reicht laut Mensch).
---

author: Mensch
created: 2026-12-19 14:33
---
Mensch-Entscheidung 2026-12-19: F7 wird nicht umgesetzt - die Berechtigungs-Verschärfung (git worktree/merge/branch für den Orchestrator sperren) wird abgelehnt, das Restrisiko ist akzeptiert. F2, F3, F8 sind gefixt (PR #113), F9 ist mit TASK-40.15 erledigt, F10 ist akzeptiert.
---
<!-- COMMENTS:END -->
