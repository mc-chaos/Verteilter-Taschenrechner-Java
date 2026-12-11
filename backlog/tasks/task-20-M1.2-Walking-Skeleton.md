---
id: TASK-20
title: 'M1.2: Walking Skeleton'
status: To Do
assignee: []
created_date: '2026-12-11 16:44'
updated_date: '2026-12-11 20:33'
labels: []
milestone: M1
dependencies: []
references:
  - docs/SPECS.md
type: feature
ordinal: 20000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Eine Berechnung läuft durch: Web-UI -> nginx -> REST -> SOAP asynchron -> Backend rechnet -> H2 und Artemis -> Frontend liest Ergebnis und Historie -> Anzeige (oben Rechnen unten Historie).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Ein E2E-Test rechnet 6 mal 7 und sieht 42 in der Anzeige
- [ ] #2 Das Ergebnis steht in H2 und in Artemis
- [ ] #3 Ein Trace enthält Spans von Frontend und Backend mit Correlation-ID
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 20:33
---
Judge: fail-mit-Auflagen. #1 erfuellt (Robot 6*7=42, 4/4), #2 erfuellt (H2 INSERT + Artemis-Reply). #3 offen: kein Nachweis einer gemeinsamen Trace-ID mit Frontend- und Backend-Spans und Correlation-ID im Collector (nur Zaehler, verbosity basic); Backend extrahiert kein traceparent. Auflage A1: versionierter Nachweis docs/nachweise/TASK-20.md. Vote: review/judge/TASK-20.md
---
<!-- COMMENTS:END -->
