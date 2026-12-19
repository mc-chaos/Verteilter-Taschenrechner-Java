---
id: TASK-34.7.10
title: Automated authentication and authorization test suite
status: Done
assignee:
  - '@prover'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 14:48'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.10.1
  - TASK-34.7.10.2
  - TASK-34.7.10.3
  - TASK-34.7.10.4
parent_task_id: TASK-34.7
type: feature
ordinal: 62000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: add automated tests under `tests/` for token rejection (missing token and wrong audience and wrong typ and expired token and id_token as bearer) and for role checks and for ownership including the admin and timeout cases; add an E2E login and logout against the HTTPS entry point; check certificate chain and expiry without globally disabling verification; update `tests/README.md` and `tests/observability/README.md` to the HTTPS endpoint and tokens.

Out of scope: application code; findings go back to the responsible task.

Container task (no direct implementation): Umsetzung erfolgt in den Untertasks TASK-34.7.10.1 TASK-34.7.10.2 TASK-34.7.10.3 TASK-34.7.10.4. Dieser Eltern-Task ist erledigt, wenn alle seine Untertasks erledigt sind.

Order: container task, the implementation order is carried by its subtasks.
Dependencies: none of its own, it depends on all of its subtasks (TASK-34.7.10.1, TASK-34.7.10.2, TASK-34.7.10.3, TASK-34.7.10.4).
Executing role: none, it is a container.
Write area: none, the write areas are carried by its subtasks.
Proof: the container is done when all of its subtasks are done (TASK-34.7.10.1, TASK-34.7.10.2, TASK-34.7.10.3, TASK-34.7.10.4).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Tests prove that every component rejects a missing token and a token with wrong audience or wrong typ.
- [ ] #2 Tests prove the ownership rules for users and admin including the refusal of timeout entries decided in PDR-001.
- [ ] #3 An E2E test runs browser login and RP-initiated logout against the HTTPS entry point on port 8443.
- [ ] #4 The browser tests check certificate chain and expiry and do not disable verification globally.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 14:45
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Checks routed to the test task. (1) F9: SOAP-CARRIER-CC and JMS-MAC-CC are checked here. (2) AUTH-REFRESH-CC, READ-TIMEOUT-GRACE and READ-PENDING-REG are checked here. (3) VC-H7 and READ-1 inside the 60 s grace window. (4) The checks named in section 7.8 of the per-user design are discharged here.
---

author: orchestrator
created: 2026-12-13 14:47
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Additional routing from the Review gate of Story 34.5. (1) F1 is discharged by VC-H7; the proof runs in this task. (2) F2 is discharged for the design gate; the proof of FE-OTLP-NEG runs in 34.7.5 and 34.7.9 and its result is recorded for acceptance.
---

author: chronicler
created: 2026-12-14 14:47
---
Container stays open (checked by chronicler for TASK-34.7.11 on 2026-12-14): TASK-34.7.10.1, TASK-34.7.10.2 and TASK-34.7.10.3 are Done, but TASK-34.7.10.4 is still In Progress. Per the container rule (done only when all subtasks are done) TASK-34.7.10 therefore remains To Do; close it once TASK-34.7.10.4 is Done.
---
<!-- COMMENTS:END -->
