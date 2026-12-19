---
id: TASK-34.7.9
title: Short-lived OTLP browser token and authenticated OTLP entry path
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 14:47'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.9.1
  - TASK-34.7.9.2
  - TASK-34.7.9.3
parent_task_id: TASK-34.7
type: feature
ordinal: 61000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: issue a short-lived OTLP browser token with its own audience and own scope that is never the API access token; attach it in `services/webui/otel.js` and forward the Authorization header through the `/otlp/` location in nginx; silently renew an expired telemetry token without showing an error to the user.

Out of scope: the collector authentication (TASK-34.7.8).

Container task: implementation happens in the subtasks TASK-34.7.9.1 TASK-34.7.9.2 and TASK-34.7.9.3. This parent task is done when all its subtasks are done.

Order: container task, the implementation order is carried by its subtasks.
Dependencies: none of its own, it depends on all of its subtasks (TASK-34.7.9.1, TASK-34.7.9.2, TASK-34.7.9.3).
Executing role: none, it is a container.
Write area: none, the write areas are carried by its subtasks.
Proof: the container is done when all of its subtasks are done (TASK-34.7.9.1, TASK-34.7.9.2, TASK-34.7.9.3).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The browser sends telemetry with a short-lived token of its own audience that is never the API access token.
- [x] #2 The /otlp/ proxy forwards the Authorization header unchanged.
- [x] #3 An expired telemetry token is silently renewed and the user sees no error.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12: D7. Fix the lifetime and the issuer of the OTLP token and address the flooding risk that any collector audience token can write telemetry. Evidence: ADR-014:41-50, TASK-34.4.7:86.
---

author: orchestrator
created: 2026-12-13 14:45
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Duties routed to the implementation task. (1) VC-16 and F2: discharge the audience inspection and the negative test FE-OTLP-NEG before acceptance. (2) S11: implement the flooding mitigation decided in 34.6. (3) VC-7: token type check for the collector.
---

author: chronicler
created: 2026-12-14 14:47
---
Container closed by chronicler (TASK-34.7.11, 2026-12-14): all subtasks TASK-34.7.9.1, TASK-34.7.9.2 and TASK-34.7.9.3 are Done (verified via backlog task view --plain, EXIT:0). No own implementation; AC1-AC3 discharged by the subtasks.
---
<!-- COMMENTS:END -->
