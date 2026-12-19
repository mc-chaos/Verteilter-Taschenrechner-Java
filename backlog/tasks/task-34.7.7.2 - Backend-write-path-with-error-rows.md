---
id: TASK-34.7.7.2
title: Backend write path with error rows
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:15'
updated_date: '2026-12-14 02:49'
labels: []
dependencies:
  - TASK-34.7.7.1
  - TASK-34.7.5
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.7
type: feature
ordinal: 113000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 2 of 5 within 34.7.7 (parallel with 34.7.7.3 after 34.7.7.1). The backend insert and the frontend timeout write are independent code; only their interaction (unique conflict and supersede) is joined by the both-order test in 34.7.10.4.

Dependencies: TASK-34.7.7.1 (schema and columns exist). TASK-34.7.5 (token validation and principal derivation on every Java service; other lane).

Executing role: smith.

Write area: backend/ (backend packages only).

Result: persist owner and status and error_code and resolved_at for done and error outcomes before publish (DH section 3 item 2). Error rows are stored end to end so the read rule can expose them to the owner and admin.

Proof: VC-H5 test in TASK-34.7.10.1 run by prover (READ-2 and MIG-4); evidence recorded in TASK-34.7.10.1.

Verification conditions: VC-H5 (error row end to end).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Backend persists owner and status and error_code and resolved_at for a successful calculation before publish.
- [x] #2 Backend persists owner and status and error_code and resolved_at for an error calculation before publish so the row is readable as an error entry.
- [x] #3 Owner is derived from the validated principal sub and no request input can set it.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 02:49
---
Implemented in backend/src/main: CalculationRepository.saveDone/saveError persist owner, status, correlation_id, error_code and resolved_at (CURRENT_TIMESTAMP) for done and error rows; CalculationEndpoint derives owner from the validated JWT sub and writes the row before publishing the reply, with a generic log on a unique conflict. Verification: ./mvnw -q -pl backend -am test -> exit 0 (66 tests, 0 failures); CalculationEndpointTest -> exit 0 (3 tests); H2 schema check: done and error inserts accepted, status/error_code/owner/resolved_at correct. VC-H5 proof remains in TASK-34.7.10.1 (prover).
---
<!-- COMMENTS:END -->
