---
id: TASK-137
title: WebUI header always shows the project name Java
status: Done
assignee: []
created_date: '2026-12-21T20:29:00Z'
updated_date: '2026-12-28T19:59:00Z'
field_updated_at:
  status: '2026-12-28T19:59:00.172Z'
  content: '2026-12-28T19:59:00.172Z'
labels: []
milestone: m-6
dependencies: []
references:
  - docs/SPECS.md
type: feature
ordinal: 252000
workflow_history:
  - at: '2026-12-28T19:59:00Z'
    from: To Do
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Directive of the human (2026-12-21): the header of the WebUI always shows which project provides the WebUI. For this project the header shows Java so the stacks can be told apart when running in parallel.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The WebUI header always displays the project name Java
- [ ] #2 The project name is visible on every page and in every session state
- [ ] #3 A test verifies the project name in the WebUI header
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T19:59:00Z

---

Superseded and cancelled under Restart v2 (Workroot TASK-2, human decision 2026-12-28 via TASK-155): milestone m-6 Replace SOAP with gRPC is cancelled/superseded. This task was never executed; docs/adr/ADR-016-replace-soap-with-grpc.md does not exist. Any still-valid WebUI requirement remains in docs/SPECS.md and will be re-planned in M7. Closed with status Done per project convention for superseded tasks (TASK-50 option A).

---
<!-- COMMENTS:END -->
