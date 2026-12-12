---
id: TASK-21
title: 'M1.3: Breite und Fehlerfälle'
status: Done
assignee: []
created_date: '2026-12-11 16:44'
updated_date: '2026-12-12 00:40'
labels: []
milestone: M1
dependencies: []
references:
  - docs/SPECS.md
type: feature
ordinal: 21000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Alle vier Operatoren BigInteger negative Zahlen ganzzahlige Division gegen null Null als Operand abgelehnt Operandenlänge begrenzt Timeout-Anzeige DE/EN-Umschalter Cleanup-CLI (letzte 10 Einträge Dry-Run und --apply).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Jede Regel aus docs/SPECS.md Abschnitt 5 hat einen Test
- [ ] #2 Cleanup behält genau die letzten 10 Einträge
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-12 00:29
---
Judge-Votum TASK-21 (026e75e): fail-mit-Auflagen. Vollvotum: review/judge/TASK-21.md im Worktree m1-task-21-breadth. Eigener Lauf: 31 Tests gruen (backend 13, frontend 18). #2 Cleanup letzte 10: erfuellt (CleanupCliTest:51-118, KEEP=10 CleanupCli.java:35, FOR UPDATE :128). #1 teilweise: Operatoren/BigInteger/negativ/Truncation/div0/Null-Operand/100 Stellen/DE-EN (calculator.robot:32)/Server-Timeout getestet. Auflagen: A1 Test Null-Ergebnis erlaubt (5-5=0, FR-4) fehlt; A2 Test Timeout-Anzeige WebUI (app.js:73,76) fehlt, nur Server-Status getestet; A3 Test CleanupCli.run Dry-Run/--apply-Bestaetigung fehlt (nur excessIds/deleteExcess getestet). TASK-28 geschlossen: F1 app.js:66 encodeURIComponent; F4 5 Testklassen + starter-test; F5 ReplyConsumerTest:39,65 + PendingResultsTest:29. Hinweis ohne Auflage: --help fehlt (CleanupCli.java:53 Exit 2), in FR-19 nicht gefordert. Keine neuen TODOs.
---

author: judge
created: 2026-12-12 00:33
---
Judge-Neuvotum TASK-21 (7461e2f): pass. Vollvotum: review/judge/TASK-21.md im Worktree m1-task-21-breadth. Eigener Lauf ./mvnw test: Exit 0, 43 Tests (backend 18, frontend 25), 0 Failures. Auflagen geschlossen: A1 CalculationServiceTest.java:44-69 (5-5=0, -3+3=0, Null-Operand add/sub/mul, Dividend INVALID_OPERAND vs Divisor DIVISION_BY_ZERO); A2 WebUiTimeoutMessageTest.java:24-37 (EN/DE-Timeouttexte + Rendering in app.js:73,76, statischer Quelltest) + PendingResultsTest.java:63-65 (Status/Error-Code timeout); A3 CleanupCliTest.java:130-183 fuenf run-Tests (Dry-Run, apply bestaetigt/abgebrochen, <10 No-Op, unbekanntes Argument Exit 2). #1 und #2 erfuellt, TASK-28 F1/F4/F5 weiterhin geschlossen. Keine neuen TODOs. Hinweis ohne Auflage: --help fehlt (FR-19 fordert es nicht); Doku/CHANGELOG ist Sache des Documentation-Gates.
---
<!-- COMMENTS:END -->
