---
id: TASK-156.3
title: '[story] Walking skeleton: one calculation end to end'
status: To Do
assignee: []
created_date: '2026-12-28T15:48:54Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.2
references:
  - docs/SPECS.md
  - docs/concept.md
  - docs/architecture.md
parent_task_id: TASK-156
type: task
ordinal: 274000
workflow_history:
  - at: '2026-12-28T15:48:54Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Restart v2 walking skeleton per docs/SPECS.md and docs/concept.md: one calculation flows from the browser UI via nginx and REST to the frontend, one-way SOAP with correlation ID to the backend, computation, H2 persistence and Artemis reply, frontend reads current result and history, UI shows result and history; observability trace with frontend and backend spans. Split into leaf tasks before implementation.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 An E2E test computes 6 * 7 and sees 42 in the WebUI
- [ ] #2 The result is stored in H2 and delivered over Artemis
- [ ] #3 One trace contains frontend and backend spans with the correlation ID
- [ ] #4 PR is green and merged with main synced 0 0
<!-- AC:END -->
