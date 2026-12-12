---
id: TASK-20
title: 'M1.2: Walking Skeleton'
status: Done
assignee: []
created_date: '2026-12-11 16:44'
updated_date: '2026-12-12 00:10'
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

author: judge
created: 2026-12-11 20:45
---
Judge re-run: pass. A1 closed: docs/nachweise/TASK-20.md shows one trace df64d7382ec692b056e0b51beb7e6783 with frontend span cef291899f56372b and backend span 3deaf58d5770295a, correlationId ee0c7fac-b02b-4666-bb32-c785d10687f6 on both; backend propagation in CalculationEndpoint.java (b189a6f). #1 and #2 remain met; own mvnw clean verify BUILD SUCCESS. Vote: review/judge/TASK-20.md
---
<!-- COMMENTS:END -->
