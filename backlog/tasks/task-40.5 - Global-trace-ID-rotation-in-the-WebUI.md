---
id: TASK-40.5
title: Global trace ID rotation in the WebUI
status: Done
assignee:
  - smith
created_date: '2026-12-13 11:50'
updated_date: '2026-12-19 02:31'
labels: []
milestone: m-5
dependencies:
  - TASK-40.4
parent_task_id: TASK-40
type: feature
ordinal: 80000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
On the initial load of the start page nginx creates the trace ID as the first service. For every further calculation the WebUI creates the new trace ID as the first service. A new trace ID is used as soon as a calculation is triggered - all following WebUI requests use it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Triggering a calculation replaces the current trace ID globally: every following WebUI request carries the new ID
- [x] #2 The frontend and the backend continue the received trace ID instead of starting a new trace
- [x] #3 On the initial load of the start page nginx creates the trace ID as the first service
- [x] #4 For every further calculation the WebUI creates the new trace ID as the first service
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 02:31
---
Merged via PR #105 (8cd210f). Evidence per AC: boundary tests 3/3 (trace_webui_boundary.mjs: rotate/carry tests), trace_propagation.sh + SOAP client traceparent propagation, nginx.conf:75 injects traceparent meta on initial load. otel-tui runtime display remains in TASK-40.15.
---
<!-- COMMENTS:END -->
