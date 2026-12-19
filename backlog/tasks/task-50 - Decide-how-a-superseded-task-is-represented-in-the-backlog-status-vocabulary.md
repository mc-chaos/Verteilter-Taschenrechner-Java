---
id: TASK-50
title: Decide how a superseded task is represented in the backlog status vocabulary
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 15:46'
updated_date: '2026-12-18 18:19'
labels: []
milestone: m-4
dependencies: []
type: task
ordinal: 109000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The human decided on 2026-12-13 that both Kanidm spike tasks TASK-34.1.1.1 and TASK-34.1.1.2 are closed because ADR-010 decided in favour of Rauthy. The project knows only the three task statuses To Do, In Progress and Done, as configured in backlog/config.yml; there is no status for superseded or abandoned work. The task management rules mention Blocked, which is not configured. Option A, recommended: close both spike tasks with status Done and a comment that names ADR-010 and states that the spikes were never executed. Option B: add a status such as Cancelled to backlog/config.yml and to docs/task-management.md, and close both spike tasks with it; this changes the status vocabulary for the whole project. The human decision is recorded in TASK-34.9; its third acceptance criterion requires the status value to be confirmed by the human.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The human selects one option.
- [x] #2 Both Kanidm spike tasks are closed with the selected status.
- [x] #3 The closing comment of each spike task names ADR-010 and states that the spike was not executed.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-18 18:19
---
Option A chosen. Both Kanidm spike tasks (TASK-34.1.1.1, TASK-34.1.1.2) closed as Done. Each closing comment names ADR-010 and states the spike was not executed.
---
<!-- COMMENTS:END -->
