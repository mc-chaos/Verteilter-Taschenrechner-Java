---
id: TASK-34.7.10.1
title: API migration read-rule retention tests
status: Done
assignee:
  - '@prover'
created_date: '2026-12-13 16:16'
updated_date: '2026-12-14 09:13'
labels: []
dependencies:
  - TASK-34.7.5
  - TASK-34.7.7.1
  - TASK-34.7.7.2
  - TASK-34.7.7.3
  - TASK-34.7.7.4
  - TASK-34.7.7.5
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.10
type: feature
ordinal: 117000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 1 of 4 within 34.7.10 (follows its implementation dependencies; can run in parallel with 34.7.10.2/34.7.10.3 once deps are green).

Dependencies: TASK-34.7.5 (token validation and principal derivation; other lane). TASK-34.7.7.1 to TASK-34.7.7.5 (schema/write/read/retention implementation).

Executing role: prover.

Write area: tests/ only.

Result: automated API and integration checks MIG and READ and HIST and RET of the design including READ-1 inside the grace window and the TASK-48 retention cases. Includes token-negative API checks API-4 (token without sub on a user read path; anchor for TASK-34.7 AC7) and API-5 (id_token as bearer) and wrong-issuer negative case (VC-13) and an independent counter-check of VC-1. The retention-exception test explicitly verifies the human decision from TASK-48: only the one configured RETENTION_ADMIN_SUB with marker keeps the exemption and retention never reads the IdP; missing marker or mismatch aborts before first deletion; after a re-creation of the admin account detected by bootstrap reconcile retention deletes nothing until the configuration is adjusted; the rows of the former admin are then treated as an ordinary owner and capped at ten. It also verifies that a second admin sub receives no exemption.

Proof: green run of this subtask recorded as evidence in the task (command plus output or report file under docs/nachweise/TASK-34.7.10.1.md linked from the task). Evidence includes API-4/API-5/wrong-issuer/VC-1 counter-check results.

Verification conditions: VC-H1 (migration and retention evidence) VC-H2 (HIST-1 HIST-2) VC-H4 (READ-4 READ-PENDING-REG) VC-H5 (READ-2 MIG-4) VC-H7 (READ-1 inside grace window) VC-13 (wrong issuer negative case) VC-1 (independent counter-check) API-4 API-5.

This test checks Option A of the decision from TASK-48.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 MIG tests prove schema/migration/backfill behavior including configured admin sub source and idempotence (MIG-1 to MIG-4 as applicable).
- [x] #2 READ and HIST tests prove owner binding and admin union and uniform 404 cases and READ-1 inside the grace window and READ-2 READ-4 READ-PENDING-REG HIST-1 HIST-2.
- [x] #3 RET tests prove per-user retention and TASK-48: only configured RETENTION_ADMIN_SUB with marker is exempt and retention never reads the IdP; missing marker or mismatch aborts before first deletion; re-created admin detected by bootstrap reconcile causes no deletion until config adjusted; former admin rows then capped at ten; second admin sub not exempt.
- [x] #4 Token-negative API checks prove API-4 (token without sub rejected with HTTP 401 on a user read path; anchor for TASK-34.7 AC7) and API-5 (id_token used as bearer rejected) and wrong issuer rejected (VC-13 negative case) and an independent VC-1 counter-check is recorded.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: prover
created: 2026-12-14 09:11
---
Prover run: bash tests/m4/run.sh in worktrees/M4/task-34-authentication -> exit 1. 62 checks pass, 4 fail, all from one product finding.

Finding F1 (blocking AC #2): the admin role from the bearer token never reaches the resource server. SecurityConfig declares the bean as Converter<Jwt, AbstractAuthenticationToken>, but Spring Security 7 JwtConfigurer looks up a bean of runtime type JwtAuthenticationConverter (javap: getBeanNamesForType(JwtAuthenticationConverter.class)). The bean is therefore not applied and the default scope converter is used. Evidence: the converter itself maps roles=[admin] to ROLE_ADMIN, yet GET /api/history with an admin bearer token returns only 10 own rows instead of the 30-row union, and GET /api/results/{foreign done|error} returns 404 instead of 200. Owner: frontend SecurityConfig (TASK-34.7.5/34.7.6 lane). Not fixable in the prover write area (tests/ only).

Failing checks: HIST-2 (expected 30, actual 10), HIST-2c (3 owners, actual 1), READ-2 and READ-2b (expected 200, actual 404).
Completed test files: tests/m4/run.sh, tests/m4/README.md, tests/m4/src (harness). Log: tmp/m4/last-run.log (gitignored).
AC #1 (MIG-1..4), #3 (RET + TASK-48), #4 (API-4, API-5, VC-13, VC-1 counter-check) are met. AC #2 is open due to F1.
---

author: prover
created: 2026-12-14 09:13
---
Re-run after the smith fix of F1 in SecurityConfig: bash tests/m4/run.sh -> EXIT:0, 80 checks passed, 0 failed. AC #1-#4 checked; task done.
---
<!-- COMMENTS:END -->
