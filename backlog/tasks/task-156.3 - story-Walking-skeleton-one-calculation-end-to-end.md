---
id: TASK-156.3
title: '[story] Walking skeleton: one calculation end to end'
status: In Progress
assignee: []
created_date: '2026-12-28T15:48:54Z'
updated_date: '2026-12-28T20:16:16Z'
field_updated_at:
  content: '2026-12-28T15:54:53.282Z'
  status: '2026-12-28T20:16:16.980Z'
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
  - at: '2026-12-28T20:16:16Z'
    from: To Do
    status: In Progress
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

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T15:54:53Z

---

Planned and split into leaf tasks TASK-156.3.1..TASK-156.3.6 (contract; backend; frontend; WebUI/nginx; compose stack; E2E and trace proof). Implementation of TDD tests under src/test awaits human decision TASK-156.4 or a transitional write-capable role.

---
<!-- COMMENTS:END -->
