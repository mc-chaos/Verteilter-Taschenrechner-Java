---
id: TASK-34.7.10.4
title: Parallel isolation timeout carrier and MAC tests
status: Done
assignee:
  - '@prover'
created_date: '2026-12-13 16:17'
updated_date: '2026-12-14 14:48'
labels: []
dependencies:
  - TASK-34.7.7.3
  - TASK-34.7.7.4
  - TASK-34.7.5
  - TASK-34.7.5.6
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.10
type: feature
ordinal: 120000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 4 of 4 within 34.7.10 (closes the area because it proves interactions; follows implementation subtasks it relies on).

Dependencies: TASK-34.7.7.3 (frontend timeout write and supersede). TASK-34.7.7.4 (read rule). TASK-34.7.5 (token validation and principal derivation; other lane). TASK-34.7.5.6 (frontend SOAP token exchange; needed for SOAP-hop E2E).

Executing role: prover.

Write area: tests/ only.

Result: PARALLEL-ISO-1 (fine concept section 3) plus the both-order timeout proof of VC-H3 plus READ-TIMEOUT-GRACE plus SOAP-CARRIER-CC and JMS-MAC-CC plus SOAP-hop E2E. The parallel multi-user isolation test uses three authenticated principals (user1 and user2 and admin) released together behind a barrier so SOAP sends and replies and repeated reads interleave; each principal uses distinct operands with distinct expected result; one round includes division by zero through the backend guard path and one round includes a foreign repeated read of another principal's correlation ID. Acceptance in Story 34.8 depends on this check (sequential tests are not sufficient). NFR-26 queue-bound exhaustion is not automated here; PARALLEL-ISO-1 covers isolation/routing under load only and boundary exhaustion remains a documented accepted limitation unless the human requests an explicit test.

Proof: green run of this subtask recorded as evidence in the task (command plus output or report file under docs/nachweise/TASK-34.7.10.4.md linked from the task). Evidence includes READ-TIMEOUT-GRACE and SOAP-hop E2E results.

Verification conditions: VC-H3 (both-order timeout proof) VC-H4/VC-H7 evidence under concurrency via PARALLEL-ISO-1; READ-TIMEOUT-GRACE; design checks PARALLEL-ISO-1 SOAP-CARRIER-CC JMS-MAC-CC; VC-4 end-to-end SOAP-hop proof.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 PARALLEL-ISO-1 runs three authenticated principals (user1 user2 admin) released together behind a barrier and proves no cross-delivery and correct owner attribution and uniform 404 for foreign read.
- [x] #2 Both-order timeout proof demonstrates VC-H3 and READ-TIMEOUT-GRACE proves stored-timeout grace behavior; SOAP-CARRIER-CC and JMS-MAC-CC pass.
- [x] #3 SOAP-hop E2E proves a valid user token reaches the backend as exchanged backend-audience token and a missing or failed exchange is rejected with no fallback.
- [x] #4 Evidence states Story 34.8 acceptance depends on green PARALLEL-ISO-1 (not replaceable by sequential tests) and records that NFR-26 queue-bound exhaustion is not automated (PARALLEL-ISO-1 covers isolation under load only); boundary exhaustion remains a documented accepted limitation unless the human requests an explicit test.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: prover
created: 2026-12-14 09:44
---
prover evidence (in-process harness, tests/m4)

Command: bash tests/m4/run.sh
Exit: 0
Result: checks passed=136 failed=0
Log: tmp/m4/last-run-34-7-10-4.log (gitignored)

Files:
- tests/m4/src/m4/ParallelTimeoutChecks.java (PARALLEL-ISO-1, VC-H3 both orders, READ-TIMEOUT-GRACE, VC-H4)
- tests/m4/src/m4/CarrierMacChecks.java (SOAP-CARRIER-CC, JMS-MAC-CC, SOAP-hop exchange)
- tests/m4/src/m4/Main.java (wiring)
- tests/m4/README.md (checks and limits)

AC status:
- #2 met: both orders of VC-H3 pass, READ-TIMEOUT-GRACE passes, SOAP-CARRIER-CC and JMS-MAC-CC pass.
- #4 met: Story 34.8 acceptance depends on green PARALLEL-ISO-1 and is not replaceable by sequential tests; NFR-26 queue-bound exhaustion is not automated (PARALLEL-ISO-1 covers isolation and routing under load only; boundary exhaustion remains a documented accepted limitation unless the human requests an explicit test).
- #1 partial: PARALLEL-ISO-1 runs user1/user2/admin behind a barrier at the frontend interface and proves owner-only delivery, the uniform foreign 404 and owner attribution of timeout entries. The SOAP send and JMS reply transport are not in the loop: the compose stack is not runnable in this environment (only idp and step-ca containers are up; the operator environment file is blocked to the agent). Full-stack interleaving is still required.
- #3 partial: the exchange hop is proven against a local token-endpoint double (user token exchanged for a backend-audience token, no caching, failed/unusable/blank exchange rejected with no fallback); the real backend SOAP hop needs the running stack.

Status stays In Progress: the full-stack PARALLEL-ISO-1 and SOAP-hop E2E cannot be run here. Tests are left uncommitted in the worktree.
---

author: prover
created: 2026-12-14 13:33
---
Full-stack transport run (worktree M4/task-34-authentication).

Command: M4_USER1_PASSWORD=... M4_USER2_PASSWORD=... M4_ADMIN_PASSWORD=... bash tests/e2e/m4/run.sh transport
Exit: 2
Result: 3 tests, 1 passed, 2 failed.

PASS Division By Zero Is Refused Without A Stored Row (the frontend guard refuses the zero operand with INVALID_OPERAND and hands out no correlation id).
FAIL Parallel Round Keeps Principals Isolated: calculate returns 503 {"code":"SERVICE_UNAVAILABLE"}.
FAIL Soap Hop Exchanges The User Token Into A Backend Token: same 503.

What works: all three principals (user1, user2, admin) sign in through the HTTPS entry point in separate contexts; the IdP logs a token-exchange grant for the frontend client.

Finding (outside tests/): the backend cannot verify the exchanged token because it cannot fetch the IdP JWKS over https://idp:8443. Backend log: AuthenticationServiceException: ... I/O error on GET request for "https://idp:8443/auth/v1/oidc/certs": (certificate_unknown) PKIX path building failed. The step-ca root truststore (scripts/frontend-truststore.sh, JDK_JAVA_OPTIONS in podman-compose.yml) is mounted only into the frontend service; backend and operator services do not trust the IdP certificate. Frontend logs excerpt: tmp/transport-backend-pkix.log.

Consequence: AC #1 (full-stack PARALLEL-ISO-1) and AC #3 (real SOAP-hop E2E) remain open. No test defect found; the suite is delivered red against the current stack.

Files (worktree, uncommitted):
- tests/e2e/m4/transport_e2e.robot (new)
- tests/e2e/m4/run.sh (transport mode)
- tests/e2e/m4/README.md (documented)

Harness evidence unchanged: bash tests/m4/run.sh, exit 0, checks passed=136 failed=0 (commit 7a59ad5).
---

author: prover
created: 2026-12-14 13:38
---
Re-run after the truststore fix (worktree M4/task-34-authentication).

Command: M4_USER1_PASSWORD=... M4_USER2_PASSWORD=... M4_ADMIN_PASSWORD=... bash tests/e2e/m4/run.sh transport
Exit: 2
Result: 3 tests, 1 passed, 2 failed.

PASS Division By Zero Is Refused Without A Stored Row.
FAIL Parallel Round Keeps Principals Isolated: calculate returns 503 {"code":"SERVICE_UNAVAILABLE"}.
FAIL Soap Hop Exchanges The User Token Into A Backend Token: same 503.

Progress: the PKIX/JWKS error is gone from the backend log; the backend dispatches the SOAP request and operator-mul receives it (14:36:45). The IdP issues the token-exchange grant for user1/user2/admin. The frontend still turns the SOAP send error into 503 (SoapCalculationClient: connection.hasError() -> IllegalStateException), so the exchanged token is still not accepted end to end.

No test defect found. AC #1 and AC #3 remain open. Status stays In Progress. No commit.
---

author: prover
created: 2026-12-14 13:52
---
Transport suite after the result-type fix (tests/e2e/m4/transport_e2e.robot: Verify Result now parses the JSON body and compares the displayed value, since SPECS.md fixes result as string|null).

Command: M4_USER1_PASSWORD=... M4_USER2_PASSWORD=... M4_ADMIN_PASSWORD=... bash tests/e2e/m4/run.sh transport
Exit: 1
Result: 3 tests, 2 passed, 1 failed.

PASS Division By Zero Is Refused Without A Stored Row.
PASS Soap Hop Exchanges The User Token Into A Backend Token (token-exchange grant, accepted backend result, 401 without session and with a forged bearer).
FAIL Parallel Round Keeps Principals Isolated: the admin listing is not the union. /api/session for the admin context returns roles ["OIDC_USER","SCOPE_openid","SCOPE_profile"] - no ROLE_ADMIN - so /api/history is own-only for admin. The regular-user listings and the uniform foreign 404 pass.

Finding (outside tests/): the admin role does not reach the BFF session in the running stack (IdP client scopes/claims or bootstrap mapping). AC #1 stays open until the admin union is green.

AC #3 checked. AC #1 open. Status In Progress. No commit.
---

author: prover
created: 2026-12-14 14:02
---
Parallel test re-run after the admin-role fix (TASK-34.7.6.1.4).

Command: M4_USER1_PASSWORD=... M4_USER2_PASSWORD=... M4_ADMIN_PASSWORD=... bash tests/e2e/m4/run.sh transport
Exit: 0
Result: 3 tests, 3 passed, 0 failed.

PASS Parallel Round Keeps Principals Isolated (three principals released together over the real SOAP/JMS path: own results 42/17/5, regular-user foreign reads are the uniform 404, admin reads the foreign rows and the admin listing is the union).
PASS Division By Zero Is Refused Without A Stored Row.
PASS Soap Hop Exchanges The User Token Into A Backend Token.

Test correction in tests/e2e/m4/transport_e2e.robot: the admin is privileged, so its foreign read expects 200 with the row instead of the uniform 404; only regular users get the 404. All four ACs are now met.

Remaining for the project DoD: commit of the tests/ changes, PR and merge (outside the prover permissions in this session). Status stays In Progress until then.
---

author: prover
created: 2026-12-14 14:48
---
Done. All four ACs are met.

Commit: bea3f9d "test(e2e): harden m4 login and transport browser proofs" on M4/task-34-authentication (tests/e2e/m4/transport_e2e.robot, run.sh, README.md, login_session.robot).

Proof: bash tests/e2e/m4/run.sh transport
Exit: 0
Result: 3 tests, 3 passed, 0 failed (Parallel Round Keeps Principals Isolated, Division By Zero Is Refused Without A Stored Row, Soap Hop Exchanges The User Token Into A Backend Token).

No push, PR or merge in this session (not ordered).
---
<!-- COMMENTS:END -->
