---
id: TASK-31
title: 'M3: microservices'
status: Done
assignee: []
created_date: '2026-12-12 01:52'
updated_date: '2026-12-12 02:49'
labels: []
dependencies: []
ordinal: 31000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Backend as a router for per-operator microservices (add, sub, mul, div); the frontend contract stays, the dispatch seam routes to the operator services.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-12 02:41
---
Judge-Votum: pass. Gepruefter Stand: worktrees/m3-microservices, Branch M3/microservices, HEAD c25b6fa (6067fd7 smith, c25b6fa warden). Eigene Laeufe: ./mvnw clean verify Exit 0 (59 Tests, 0 Failures), scripts/demo.sh Exit 0 (alle Checks PASS), trace_propagation.sh Exit 0 (Trace frontend->backend, correlation.id), podman compose config Exit 0. Abgeleitete Kriterien (keine AC im Backlog hinterlegt) erfuellt: vier Operator-Services aus einem Image je ein Operator (RemoteCalculator.java:27,37-46; podman-compose.yml:69-139; OperatorCalculator.java:30-46); HTTP/JSON mit 1s Timeout (OperatorController.java:21-24; CalculatorProperties.java:22; application.yml:36); SOAP+JMS-Vertrag unveraendert (git diff contract/frontend leer; CalculationEndpoint.java:103-110); Fehler -> SERVICE_UNAVAILABLE statt stillem Timeout (RemoteCalculator.java:64-77; Tests RemoteCalculatorTest.java:80-133); Allow-List ohne Interpolation (RemoteCalculator.java:27,51-54). Keine neuen TODOs, keine offenen Auflagen aus frueheren Gates (erstes Judge-Votum zu TASK-31). Dokumentation ist Aufgabe des nachfolgenden Documentation-Gates. Vollstaendiges Votum: review/judge/TASK-31.md im Worktree m3-microservices.
---
<!-- COMMENTS:END -->
