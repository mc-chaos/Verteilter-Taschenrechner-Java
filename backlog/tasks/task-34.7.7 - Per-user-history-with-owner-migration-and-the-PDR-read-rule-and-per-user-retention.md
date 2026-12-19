---
id: TASK-34.7.7
title: >-
  Per-user history with owner migration and the PDR read rule and per-user
  retention
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.7.1
  - TASK-34.7.7.2
  - TASK-34.7.7.3
  - TASK-34.7.7.4
  - TASK-34.7.7.5
parent_task_id: TASK-34.7
type: feature
ordinal: 59000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: extend the CALCULATION schema with a NOT NULL `owner` column that the write path derives from `sub` and never from the request; migrate existing rows without an owner to the admin user; apply the read rule for the history list and for `GET /api/results/{id}` exactly as validly decided in PDR-001; switch the cleanup job to per-user retention with dry-run and apply.

Out of scope: the test suite (TASK-34.7.10); documentation (TASK-34.7.11).

Container task (no direct implementation): Umsetzung erfolgt in den Untertasks TASK-34.7.7.1 TASK-34.7.7.2 TASK-34.7.7.3 TASK-34.7.7.4 TASK-34.7.7.5. Dieser Eltern-Task ist erledigt, wenn alle seine Untertasks erledigt sind.

Order: container task, the implementation order is carried by its subtasks.
Dependencies: none of its own, it depends on all of its subtasks (TASK-34.7.7.1, TASK-34.7.7.2, TASK-34.7.7.3, TASK-34.7.7.4, TASK-34.7.7.5).
Executing role: none, it is a container.
Write area: none, the write areas are carried by its subtasks.
Proof: the container is done when all of its subtasks are done (TASK-34.7.7.1, TASK-34.7.7.2, TASK-34.7.7.3, TASK-34.7.7.4, TASK-34.7.7.5).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every new calculation stores the owner derived from the sub claim of the token and no request input can set the owner.
- [ ] #2 user1 and user2 see only their own newest entries and the admin list follows the read rule decided in PDR-001.
- [ ] #3 Opening a foreign timeout entry is refused uniformly and without revealing its existence while admin reads of normal entries follow PDR-001.
- [ ] #4 Existing rows without an owner belong to the admin user and the cleanup keeps 10 entries per user.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12 on retention (Devil condition C4 of story 34.2): AC4 of this task reads that the cleanup keeps 10 entries per user. That is not the full rule: per-user retention of the newest 10 entries applies to user1 and user2, while the entries of the admin user are kept in full. The display rule C1 (up to 30 rows) stays separate. Full text in TASK-34.2.
---

author: orchestrator
created: 2026-12-13 14:45
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Duties routed to the implementation task. (1) N1: field values of the frontend timeout row for the insert and for the supersede. (2) N2: admin read of a foreign done or error entry inside the grace window, as decided in 34.6. (3) F6 residual: the restriction of the frontend database role to its own correlation IDs, with no delete and no free owner choice, is an enforceable duty of the warden role in this task. (4) S2 residual: verify that the frontend database role cannot update rows outside its own correlation IDs. (5) VC-H3: both insert orders end with timeout for the owner and the uniform 404 for others. (6) VC-H7: the in-memory store serves its owner only in every status. (7) VC-H6: the 60 s bound for stored timeout rows.
---

author: orchestrator
created: 2026-12-14 14:53
---
Container geschlossen: alle Subtasks Done (TASK-34.7.7.1 bis TASK-34.7.7.5).
---
<!-- COMMENTS:END -->
