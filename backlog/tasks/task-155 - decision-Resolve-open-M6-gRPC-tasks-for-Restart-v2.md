---
id: TASK-155
title: '[decision] Resolve open M6 gRPC tasks for Restart v2'
status: Done
assignee:
  - Mensch
created_date: '2026-12-28T15:20:35Z'
updated_date: '2026-12-28T19:58:59Z'
field_updated_at:
  status: '2026-12-28T19:58:59.567Z'
  content: '2026-12-28T19:58:59.567Z'
labels: []
milestone: m-7
dependencies: []
type: task
ordinal: 270000
workflow_history:
  - at: '2026-12-28T15:20:36Z'
    status: To Do
  - at: '2026-12-28T19:58:59Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Restart v2 (Workroot TASK-2 approved by the human on 2026-12-28) deletes all calculator software artifacts and restarts development from the existing documentation. The previous active milestone m-6 Replace SOAP with gRPC still has five open To Do tasks (TASK-134..138); TASK-134 and TASK-135 reference a missing docs/adr/ADR-016-replace-soap-with-grpc.md. Project rule milestone order says open tasks of the previous milestone block a new milestone. Question to the human: should m-6 and TASK-134..138 be cancelled or superseded for Restart v2 (gRPC re-planned later), kept open for after the v2 restart, or carried into the v2 plan? Until the human answers, the m-6 tasks stay untouched and m-7 Restart v2 proceeds on the explicit human approval.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Human decision on m-6 and TASK-134..138 is recorded in this task
- [x] #2 m-6 and the affected tasks are updated according to the decision or explicitly kept open
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T19:58:59Z

---

Human decision 2026-12-28 via Workroot TASK-2: milestone m-6 Replace SOAP with gRPC is cancelled and superseded by Restart v2; TASK-134..138 are closed with status Done as superseded and not executed, each comment names the missing docs/adr/ADR-016-replace-soap-with-grpc.md and that gRPC will be re-planned later. Milestone m-6 archived via backlog CLI so it is no longer an active old milestone; docs/PROJECT.md and CHANGELOG record the cancellation.

---
<!-- COMMENTS:END -->
