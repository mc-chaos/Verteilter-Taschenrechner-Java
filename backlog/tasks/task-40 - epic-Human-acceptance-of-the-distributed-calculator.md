---
id: TASK-40
title: '[epic] Human acceptance of the distributed calculator'
status: To Do
assignee: []
created_date: '2026-12-13 11:14'
updated_date: '2026-12-19 12:44'
labels: []
milestone: m-5
dependencies: []
references:
  - docs/SPECS.md
  - docs/observability.md
  - docs/concept.md
priority: high
type: task
ordinal: 75000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Milestone acceptance by the human. The distributed calculator is accepted when every criterion below is proven end to end: one trace per calculation across WebUI / nginx / frontend / backend / DB and MQ, full OTLP observability with business, health and nginx metrics, complete documentation and a manual run in otel-tui. Council: council concept of oh-my-opencode-slim (https://github.com/alvinunreal/oh-my-opencode-slim/blob/master/docs/council.md).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Playwright runs four rounds with random operands - one round per basic operation: addition, subtraction, multiplication and division.
- [ ] #2 Exactly one trace covers the complete run of one operation: Playwright → start page → nginx (including the trace tag in the HTML) → browser JS for every request (result and the last ten calculations) → frontend → backend (including backend micro-services) → database and message queue → frontend → WebUI.
- [ ] #3 Every WebUI request runs under this trace ID - and a newly triggered calculation replaces the trace ID globally so that all following requests use the new one.
- [ ] #4 Traces and metrics and logs are captured and exported via OTLP.
- [ ] #5 Business metrics are exported: usage per operation type and durations including percentiles.
- [ ] #6 Health metrics of the Actuator endpoints and of comparable database and message queue endpoints are exported.
- [ ] #7 nginx performance metrics are exported.
- [ ] #8 The documentation is complete: goal / plan / concept / ADR and PDR / architecture with diagrams for infrastructure and services / process description / component description / data flow diagram / security architecture / threat model for all architecture parts.
- [ ] #9 No open hints / check points / findings remain.
- [ ] #10 The Council reviewed the documentation above and approved it.
- [x] #11 A human test run passes including verification of the trace ID requirement in otel-tui.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 12:07
---
Council clarified: council concept of oh-my-opencode-slim (docs/council.md). Milestone M5 confirmed by the human. Four Playwright rounds - one per operation - confirmed.
---

author: Mensch
created: 2026-12-19 12:44
---
Menschliche Abnahme am 2026-12-19 erfolgt (TASK-40.15): vier Playwright-Runden, Trace-ID-Verhältnis in otel-tui geprüft und bestätigt.
---
<!-- COMMENTS:END -->
