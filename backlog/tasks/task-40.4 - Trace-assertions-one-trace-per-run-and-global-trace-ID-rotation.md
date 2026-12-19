---
id: TASK-40.4
title: 'Trace assertions: one trace per run and global trace ID rotation'
status: To Do
assignee:
  - prover
created_date: '2026-12-13 11:50'
updated_date: '2026-12-13 11:56'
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
- [ ] #2 The trace ID from the HTML equals the trace ID of all exported spans of that round
- [ ] #3 Requests for the result and for the last ten calculations belong to the same trace
- [ ] #4 After a new calculation is triggered the trace ID changes globally and the old ID is not used for later requests
- [ ] #5 The assertions read the OTLP export (collector or otel MCP) and fail with the offending span listed
<!-- AC:END -->
