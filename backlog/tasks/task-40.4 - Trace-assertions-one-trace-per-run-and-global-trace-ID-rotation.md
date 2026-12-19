---
id: TASK-40.4
title: 'Trace assertions: one trace per run and global trace ID rotation'
status: Done
assignee:
  - prover
created_date: '2026-12-13 11:50'
updated_date: '2026-12-19 01:37'
labels: []
milestone: m-5
dependencies:
  - TASK-40.1
  - TASK-40.2
  - TASK-40.3
parent_task_id: TASK-40
type: task
ordinal: 79000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The acceptance requires exactly one trace per complete run and a global trace ID rotation per new calculation. These assertions prove both from the OTLP export.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 For each round exactly one trace ID covers the complete chain: nginx / frontend / backend or operator services / DB / MQ / reply / WebUI
- [x] #2 The trace ID from the HTML equals the trace ID of all exported spans of that round
- [x] #3 Requests for the result and for the last ten calculations belong to the same trace
- [x] #4 After a new calculation is triggered the trace ID changes globally and the old ID is not used for later requests
- [x] #5 The assertions read the OTLP export (collector or otel MCP) and fail with the offending span listed
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 01:37
---
Implemented via PR #101 (04fd34a), tests merged in #92. AC2-AC5 proven by tests/observability/trace_webui_boundary.mjs (3/3). AC1 (full chain) remains for the runtime acceptance TASK-40.15.
---
<!-- COMMENTS:END -->
