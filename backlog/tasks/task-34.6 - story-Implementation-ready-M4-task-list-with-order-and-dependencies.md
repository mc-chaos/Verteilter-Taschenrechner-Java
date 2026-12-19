---
id: TASK-34.6
title: '[story] Implementation-ready M4 task list with order and dependencies'
status: Done
assignee:
  - backlog
created_date: '2026-12-12 15:38'
updated_date: '2026-12-13 19:54'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 40000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the fine concept and the implementation-ready task list for M4 in the backlog.

Content: tasks in implementation order with dependencies and acceptance criteria each, covering IdP and TLS and authentication and authorization in all components and the multi-user history and tests.

Rules from docs/task-management.md: each task is atomic and testable, fits one write area and one session, names its executing role and its evidence. Level prefix in the title; CLI type stays task for epic and story.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every M4 task names its order and its dependencies
- [x] #2 Every M4 task names acceptance criteria and the executing role
- [x] #3 Every M4 task fits one write area and one session
- [x] #4 The task list covers IdP and TLS and authentication and authorization and multi-user history and tests
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 18:33
---
Condition from the devil gate on story 34.1: G4 (ownership check for existing entries and timeout entries in the fine concept). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:38
---
Review finding from story 34.1: F1 High (server-side ownership rule in the fine concept). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 18:42
---
Review note from story 34.1: N1 Low (service tokens without sub on user read paths and a NOT NULL owner column). Full text in TASK-34.1.
---

author: backlog
created: 2026-12-12 19:14
---
Devil conditions from story 34.2: C4 Medium (retention semantics for admin and orphaned owners and the change to FR-19 and FR-35), C8 Low (whether FR-17 shared selector and the queue bound NFR-26 stay sufficient for multi-user operation). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 20:40
---
Devil conditions from story 34.2 (re-vote): C4 Medium (retention semantics for admin and orphaned owners and the change to FR-19 and FR-35), C8 Low (whether FR-17 shared selector and the queue bound NFR-26 stay sufficient). Full text in TASK-34.2.
---

author: backlog
created: 2026-12-12 21:17
---
Human decision of 2026-12-12 on retention (Devil condition C4 of story 34.2): admin entries are kept in full, user1 and user2 keep their newest 10; the display rule C1 is separate. The task list must reflect both rules. Full text in TASK-34.2.
---

author: orchestrator
created: 2026-12-13 14:43
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Items for the fine concept and the task list of Story 34.6. (1) S7 remainder: decide whether a newly created admin account or a second admin sub changes the retention exemption of PDR-001 C4. (2) S8: define the failure propagation of the admin API bootstrap, that is which dependent service starts are blocked and whether a transiently unreachable IdP is retried with a bound. (3) S9 remainder: concurrent multi-user isolation as an automated check; the acceptance in 34.8 depends on it. (4) S10: fix the numeric session and refresh lifetimes and their interaction with the IdP session lifetime; the values are set in 34.7.3 and proven in 34.7.6. (5) S11: name a mitigation for the flooding risk of a collector audience token; the implementation is in 34.7.9. (6) N1: define the field values of the frontend timeout row, including a, b, operator and error_code, for the insert and for the supersede. (7) N2: decide whether admin may read a foreign done or error entry inside the 60 s grace window, since FR-42 permits that read and the owner-only rule of the in-memory store refuses it. (8) S5: record the single frontend instance as an operating assumption. (9) C8 remains routed to 34.6 from the judge vote. (10) F10 is discharged by the judge vote of Story 34.5.
---

author: validator
created: 2026-12-13 19:52
---
Final round vote; supersedes the earlier vote of the same gate from 2026-12-13.
Test gate - TASK-34.6 - role validator - date 2026-12-13 - verdict PASS
Final structural check (round 6) over the 36 tasks of the 34.7 chain: 29 leaf tasks with at most four acceptance criteria (15 with three, 14 with four), every role from the role table of docs/workflow.md section 7, every write area inside its role, all 36 tasks To Do, no cycles, no real position inversion, VC-1 to VC-16 and VC-H1 to VC-H7 fully assigned, and the six changed tasks show no contradiction between description and acceptance criteria. Evidence: tmp/validator/task-34.6-tasklist6-20261213-204513analysis.log and the view logs with the same prefix. The working tree is not clean because the backlog is not committed; this rests on the CLI state.
---

author: judge
created: 2026-12-13 19:53
---
Final round vote; supersedes the earlier vote of the same gate from 2026-12-13.
Judge vote - TASK-34.6 - role judge - date 2026-12-13 - verdict PASS
AC1 PASS - every M4 implementation task names order and dependencies. AC2 PASS - every M4 implementation task names acceptance criteria and the executing role. AC3 PASS - every M4 implementation task fits one write area and one session at leaf level. AC4 PASS - the task list covers IdP and TLS and authentication and authorization and multi-user history and tests. All routed conditions from earlier gates are decided or anchored, including S7-Rest, S8, S9-Rest, S10, S11, N1, N2, S5, C8 and F10, and the human decisions TASK-47 and TASK-48 are correctly reflected. All four criteria are to be checked off. This vote rests on the files and the validator logs; the commit state could not be verified without a shell.
---

author: skeptic
created: 2026-12-13 19:53
---
Final round vote; supersedes the earlier vote of the same gate from 2026-12-13.
skeptic, 2026-12-13, vote: Go (re-vote on S1 to S14 after the revision).
S1 closed - TASK-34.7.5.6 exists for the frontend exchange and the SOAP interceptor; TASK-34.7.5.2 is receiving-side only; the fine concept maps VC-4 to both halves.
S2 closed - TASK-34.7.5.7 exists for the backend client_credentials token; TASK-34.7.5.5 is receiving-side only; the fine concept maps VC-6 to both halves.
S3 closed - TASK-34.7.3 now describes a confidential frontend client with enforced PKCE and explicitly no separate public WebUI client.
S4 closed - the human decided 3600 s (TASK-54); the fine concept gives the 1800 s and 300 s thresholds, the proof duty and the stop condition; TASK-34.7.3.1 and TASK-34.7.6.1 carry them.
S5 closed - TASK-34.7.3.3 exists and TASK-34.7.7.3 depends on it.
S6 closed - the fine concept fixes the configured admin sub with marker and generation from the bootstrap reconcile; the job never reads the IdP and aborts on missing marker or mismatch.
S7 closed - the fine concept fixes the static admin API key, the admin sub read and the fail-closed rule.
S8 closed as an assignment - API-2/4/5/6, AUTH-REFRESH-CC, cross-site POST, wrong issuer and the VC-1 counter-check are assigned to TASK-34.7.10.1 to TASK-34.7.10.3.
S9 closed - READ-TIMEOUT-GRACE is part of TASK-34.7.10.4.
S10 closed for the task path - TASK-34.7.4 depends on TASK-34.7.3.1; the fine concept order was corrected afterwards.
S11 closed - the IdP healthcheck is TASK-34.7.3.1 AC1.
S12 closed - the provisioner key mount contract is in TASK-34.7.1 and TASK-34.7.2.
S13 closed - VC-7 is TASK-34.7.8 AC4.
S14 closed - the health alignment and the cleanup client restriction are covered.
New findings from the revision: N1 the frontend restart expectation contradicted the in-memory session store - corrected in TASK-34.7.10.2; N2 the procedure cannot enforce own correlation ID - stated honestly as application-level with the atomic predicate in TASK-34.7.7.4; N3 the write area of TASK-34.7.3.3 - justified as config only. These are localized corrections, not blockers.
Reasoning: all fourteen conditions are closed and the list covers AC1 to AC7 of TASK-34.7. Commit state could not be verified without a shell.
---

author: paladin
created: 2026-12-13 19:54
---
Final round vote; supersedes the earlier vote of the same gate from 2026-12-13.
Role: paladin. Date: 2026-12-13. Vote: PASS. No blocking finding remains.
F1 CLOSED - TASK-34.7.5.6 (frontend exchange and SOAP interceptor, no fallback), TASK-34.7.5.2 (receiving-side validation only), TASK-34.7.10.4 AC3 (SOAP-hop E2E); the fine concept maps VC-4 to both halves.
F2 CLOSED - TASK-34.7.5.1 AC1 requires a present non-empty sub and HTTP 401 on the frontend bearer path.
F3 CLOSED after the last round - TASK-34.7.3.3 now states the enforceable DB boundary (no delete, restricted update field set, only the row named by the supplied correlation id) and the owner binding as application-level with the atomic predicate in TASK-34.7.7.4.
F4 CLOSED - wrong issuer and the VC-1 counter-check in TASK-34.7.10.1; AUTH-REFRESH-CC and cross-site POST in TASK-34.7.10.2; READ-TIMEOUT-GRACE in TASK-34.7.10.4.
F5 CLOSED - the fine concept fixes the bootstrap-generated value with marker, generation and staleness boundary; the job never reads the IdP; the design references that mechanism.
F6 CLOSED after the last round - nginx publishes 8443, step-ca publishes no host port, the old 8080 publication is removed in the warden task TASK-34.7.1.
F7 CLOSED after the last round - the fine concept section 7 now orders TASK-34.7.3.1 before TASK-34.7.4.
F8 CLOSED - VC-7 is TASK-34.7.8 AC4.
F9 CLOSED - podman-compose.yml is in the write areas; the split question is TASK-55 for the human.
F10 CLOSED - the fine concept fixes stage 1 as serving the owner in every status within grace; TASK-34.7.7.4 is aligned.
F11 CLOSED - the queue bound is recorded as an accepted limitation; the decision on an automated test is TASK-55.
N1 CLOSED - TASK-34.7.10.2 now states that a frontend process restart ends the sessions while a page reload and a WebUI restart preserve them.
N2 CLOSED - the provisioner key now uses a dedicated renewal UID with mode 0400, and the nginx user must not be able to read it.
N3 CLOSED - TASK-34.7.3.1 keeps only the IdP lifetime proof; the renewal behaviour is proven in TASK-34.7.6.1 and TASK-34.7.10.
Reasoning: the former blocker is closed, the list covers IdP, TLS, authentication, authorization, per-user history and tests, and the graph is acyclic. Commit state could not be verified without a shell.
---
<!-- COMMENTS:END -->
