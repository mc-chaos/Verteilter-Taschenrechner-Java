---
id: TASK-20
title: 'M1.2: Walking Skeleton'
status: To Do
assignee: []
created_date: '2026-12-11 16:44'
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
