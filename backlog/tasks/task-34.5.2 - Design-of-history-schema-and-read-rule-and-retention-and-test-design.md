---
id: TASK-34.5.2
title: Design of history schema and read rule and retention and test design
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-13 15:18'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.5
type: task
ordinal: 65000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: fix the CALCULATION schema extension with a NOT NULL owner and the migration of ownerless rows to the admin user; fix the read rule for the history list and for `GET /api/results/{id}` following the valid decisions in PDR-001 for users and admin and timeout entries; fix per-user retention for the cleanup job including dry-run and apply and name the automated checks in the test design.

Out of scope: the login and session design (TASK-34.5.1).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The schema extension for the per-user history is fixed with a NOT NULL owner and an owner migration for existing rows.
- [x] #2 The read rule for the history list and for GET /api/results/{id} is fixed following the valid decisions in PDR-001.
- [x] #3 Per-user retention for the cleanup job is fixed including dry-run and apply.
- [x] #4 The test design names the automated checks for authentication and authorization and per-user history including the certificate checks.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12 on retention (Devil condition C4 of story 34.2): the retention design must state that per-user retention of the newest 10 entries applies to user1 and user2, while the entries of the admin user are kept in full, and that the display rule C1 (up to 30 rows) is a separate rule. AC3 of this task is affected. Full text in TASK-34.2.
---

author: backlog
created: 2026-12-13 10:48
---
Human decision of 2026-12-13 on the three points the design of TASK-34.5.2 raised for confirmation. H-H1 confirmed: legacy rows from M1 to M3 receive status done and a deterministic synthetic UUID as correlation ID derived from the row id, so that they satisfy FR-44, stay unique and can be opened; excluding them would contradict PDR-001 C3. H-H2 confirmed: a foreign entry in status pending is refused with a uniform 404 also for admin, and the timeout transition wins. H-H3 confirmed: the retention cap of the newest ten entries applies to every owner that is not the admin user, and the admin exception is derived from the configured admin sub and not from a comparison with the user name. Three findings of the design lane are routed to the documentation lane of story 34.5: the statement in docs/uebergabe-m4.md about retention of migrated admin entries contradicts PDR-001 C4 and must be corrected; the data model table in docs/SPECS.md needs the error column and a nullable result to match FR-42; the status column in docs/SPECS.md needs a note that pending exists only in the in-memory store.
---
<!-- COMMENTS:END -->
