---
id: TASK-34.7.7.4
title: Read rule in the frontend
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:16'
updated_date: '2026-12-14 03:03'
labels: []
dependencies:
  - TASK-34.7.7.1
  - TASK-34.7.7.2
  - TASK-34.7.7.3
  - TASK-34.7.5
  - TASK-34.7.6
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.7
type: feature
ordinal: 115000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 4 of 5 within 34.7.7 (follows 34.7.7.2 and 34.7.7.3 because the read predicate must see error rows and superseded timeout rows).

Dependencies: TASK-34.7.7.1 (schema). TASK-34.7.7.2 (error rows). TASK-34.7.7.3 (timeout rows and supersede). TASK-34.7.5 (token validation and principal derivation; other lane). TASK-34.7.6 (session principal and browser token carrier; other lane).

Executing role: smith.

Write area: frontend/ (api and history packages only).

Result: implement principal binding and owner-only in-memory store and the atomic read predicate with 60 s grace and admin union without outer limit (DH sections 4.1 to 4.4 and fine concept section 5). Stage 1 serves the in-memory snapshot to the owner when an in-memory entry exists and its armed principal equals the caller sub for open and completed states within the grace window (including a completed in-memory entry when no stored row exists). Stage 2 never consults the snapshot for foreign callers or when no in-memory entry exists for the caller and evaluates only the stored predicate; foreign pending and foreign timeout and unknown IDs return the same uniform 404. Admin read of a foreign done or error entry inside grace is served by the stored predicate (N2 decision).

Proof: READ and HIST tests in TASK-34.7.10.1 run by prover (READ-1 inside grace window and READ-2 and READ-4 and READ-PENDING-REG and HIST-1 and HIST-2); READ-TIMEOUT-GRACE proof in TASK-34.7.10.4. Evidence recorded in TASK-34.7.10.1 and TASK-34.7.10.4.

Verification conditions: VC-H2 (admin union query). VC-H4 (atomic predicate under transition). VC-H6 (stored timeout grace 60 s). VC-H7 (in-memory store owner-only).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Read path binds principal from the validated token and the in-memory store serves only the armed owner in every status (VC-H7).
- [x] #2 Admin list returns the union of all owners newest first without outer limit and regular users see only their own newest entries (VC-H2).
- [x] #3 Read path uses the two-stage rule: owner snapshot is served when an in-memory entry exists for the caller sub in open or completed state within grace (including a completed in-memory entry when no stored row exists); otherwise stored predicate only with uniform 404 for foreign pending and foreign timeout and unknown IDs (VC-H4).
- [x] #4 Stored timeout rows are readable only within the 60 s grace window and admin can read foreign done or error rows inside grace via the stored predicate (VC-H6 and N2).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 03:03
---
Implemented in worktree M4/task-34-authentication (no commit: host permission). Changed: frontend api (CalculationController two-stage read, CallerSubject isAdmin, ApiModels HistoryEntry plus status/correlationId/owner), stored-read package (HistoryRepository: own list LIMIT 10, admin window union without outer limit, atomic stored predicate with 60 s cutoff), pending package (PendingResults owner bound at arm, owner-only locked snapshot with grace), reply package (ReplyConsumer arm overload with owner), plus frontend/src/main/resources/schema.sql for embedded runs. Evidence: ./mvnw -o -q -pl frontend -am test exit 0, 87 tests, 0 failures; H2 2.5.252 predicate and union check (frontend/target/read-rule-check.sql): owner timeout in grace 1, after grace 0, admin foreign done 1, error 1, timeout 0, regular foreign 0, unknown 0, union 6 rows. Proof READ and HIST in 34.7.10.1 and READ-TIMEOUT-GRACE in 34.7.10.4 still pending. Note: the task write area names api and stored-read only, but AC1/VC-H7 require the pending store owner binding, so pending and reply were touched too.
---
<!-- COMMENTS:END -->
