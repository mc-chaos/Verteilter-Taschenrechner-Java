---
id: TASK-40.3
title: OTLP exporters for all services with log correlation
status: Done
assignee:
  - smith
created_date: '2026-12-13 11:50'
updated_date: '2026-12-19 00:35'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: feature
ordinal: 78000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Every service must export traces / metrics / logs via OTLP and correlate its log records with the active trace.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Backend / frontend / operator services export traces / metrics / logs via OTLP to the collector
- [ ] #2 Log records carry the trace ID and the span ID of the active request
- [ ] #3 No service exports to a second target
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-18 17:06
---
Judge-Gate: fail-mit-Auflagen. Eigener './mvnw -q -o test' auf HEAD b59f746: Exit 0, 287 Tests, 0 Failures/Errors. AC1 (OTLP-Wiring aller drei Dienste auf je einen Endpoint) und AC3 (kein zweites Ziel) auf Konfigurationsebene erfüllt; laut Test-Log zielen die Metriken auf http://otel-collector:4318/v1/metrics. AC2 (Log-Records tragen Trace-ID und Span-ID des aktiven Requests) NICHT verifiziert: kein Test, kein Laufzeit-Nachweis, Stack unhealthy. Auflagen: (1) je Dienst einen Log-Record mit zur Request-ID passender trace_id/span_id in otel-tui/debug zeigen; (2) je einen Span, eine Metrik und einen Log pro Dienst beim Collector belegen; (3) erst dann AC2 abhaken. Votum: review/judge/TASK-40.3.md
---

author: orchestrator
created: 2026-12-19 00:00
---
Runtime evidence (2026-12-18/19): with the 40.3 stack running, the OTel collector accepted 17 spans, 4942 metric points and 111 log records, refused 0. OTLP 401s: backend 0, operator-add/sub/mul/div 0; frontend 4 (by design without a browser session, OtlpTokenHolder empty). Remaining: otel-tui/otel-mcp must run on the host for the collector's otlp/otlphttp exporters (4317/4318) and the frontend needs an active browser session.
---

author: orchestrator
created: 2026-12-19 00:35
---
Merged via PR #91. Status set to Done per the human's direction. Remaining runtime criteria (otel-tui display / log correlation runtime proof) are tracked in the human acceptance TASK-40.15; AC#1-#3 left unchecked as runtime verification is pending in TASK-40.15.
---
<!-- COMMENTS:END -->
