---
id: TASK-40.5
title: Global trace ID rotation in the WebUI
status: To Do
assignee:
  - smith
created_date: '2026-12-13 11:50'
updated_date: '2026-12-13 12:05'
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
- [ ] #1 Triggering a calculation replaces the current trace ID globally: every following WebUI request carries the new ID
- [ ] #2 The frontend and the backend continue the received trace ID instead of starting a new trace
- [ ] #3 On the initial load of the start page nginx creates the trace ID as the first service
- [ ] #4 For every further calculation the WebUI creates the new trace ID as the first service
<!-- AC:END -->
