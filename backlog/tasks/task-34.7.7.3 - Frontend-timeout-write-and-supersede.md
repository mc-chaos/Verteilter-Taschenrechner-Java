---
id: TASK-34.7.7.3
title: Frontend timeout write and supersede
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:16'
updated_date: '2026-12-14 02:56'
labels: []
dependencies:
  - TASK-34.7.7.1
  - TASK-34.7.7.2
  - TASK-34.7.5
  - TASK-34.7.6
  - TASK-34.7.3.3
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.7
type: feature
ordinal: 114000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 3 of 5 within 34.7.7 (parallel with 34.7.7.2 after 34.7.7.1; the interaction is covered by the both-order test in 34.7.10.4).

Dependencies: TASK-34.7.7.1 (schema and columns exist). TASK-34.7.7.2 (backend insert side for the supersede/unique-conflict interaction). TASK-34.7.5 (token validation and principal derivation on every Java service; other lane). TASK-34.7.6 (session principal and browser token carrier; other lane). TASK-34.7.3.3 (warden-provisioned frontend DB role and write-scope enforcement; named prerequisite).

Executing role: smith.

Write area: frontend/ (pending and controller packages only).

Result: implement the frontend timeout write and supersede per section 4 of the fine concept. On expiry insert a timeout row when no row exists; on supersede update only status to timeout and result to null and error_code to TIMEOUT and resolved_at to expiry decision time. The DB boundary (TASK-34.7.3.3) enforces no delete a restricted update field set and writes only the row named by the passed correlation_id; owner binding/correlation ownership is an application-layer duty supported by the atomic predicate rule in TASK-34.7.7.4 because the frontend uses a shared DB identity.

Proof: timeout insert and supersede integration test in TASK-34.7.10.4 run by prover (both orders; VC-H3); evidence recorded in TASK-34.7.10.4.

Verification conditions: VC-H3 (timeout persistence in both orders).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 On timeout expiry the frontend inserts a timeout row with armed a b operator and null result and error_code TIMEOUT and status timeout and owner from the armed principal and the armed correlation_id when no row exists.
- [x] #2 On timeout supersede the frontend updates only status and result and error_code and resolved_at and only for the row named by the passed correlation_id and only when the previous row is done or error; owner and correlation_id and a b operator remain unchanged.
- [x] #3 The write uses no reply payload values and respects the DB role boundary provided by TASK-34.7.3.3 (no delete; restricted update field set; only row named by passed correlation_id); owner/correlation ownership is enforced at application layer with TASK-34.7.7.4 atomic predicate rule.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 02:56
---
smith: implemented in the worktree M4/task-34-authentication. Files: frontend/.../pending/PendingResults.java (timeout action with the expiry decision time), frontend/.../pending/TimeoutWriter.java (transactional supersede-or-insert guarded by correlation_id and armed owner), frontend/.../api/CallerSubject.java (validated sub from the bearer or BFF principal), frontend/.../api/CalculationController.java (binds owner and armed operands at arm time). Checks: ./mvnw -pl frontend -am test exit 0 (87 tests); ad-hoc H2 harness for both orders, owner guard and idempotence exit 0; harness through the real FRONTEND_CALC triggers exit 0 (valid insert/supersede accepted, done-status insert, owner change and DELETE rejected). Integration proof VC-H3 remains with TASK-34.7.10.4.
---
<!-- COMMENTS:END -->
