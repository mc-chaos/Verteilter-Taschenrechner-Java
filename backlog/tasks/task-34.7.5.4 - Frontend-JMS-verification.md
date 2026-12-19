---
id: TASK-34.7.5.4
title: Frontend JMS verification
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:23'
updated_date: '2026-12-14 00:14'
labels: []
dependencies:
  - TASK-34.7.5.3
  - TASK-34.7.6.1
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.5
type: feature
ordinal: 127000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 5 of 7 within 34.7.5 (after 34.7.5.3 fixes canonical encoding; after 34.7.6.1 provides session consumer).

Dependencies: TASK-34.7.5.3 (canonical MAC encoding contract fixed). TASK-34.7.6.1 (session consumer in frontend context).

Executing role: smith.

Write area: frontend/ only.

Result: constant-time HMAC-SHA256 verification before delivery; invalid or flipped MAC discarded into the timeout path; one verified reply per armed consumer.

Proof: VC-5 (JMS hop) VC-14 (verifying half; flipped error flag discarded) VC-15 (frontend/verifier half during rotation when both slots accepted as configured).

Verification conditions: VC-5 VC-14 (verifying half) VC-15 (verifier side). JMS-MAC-CC is checked in 34.7.10.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Frontend verifies HMAC-SHA256 in constant time before delivering a JMS reply; verification uses the canonical encoding fixed by 34.7.5.3.
- [x] #2 A reply with invalid MAC or flipped error flag is discarded into the timeout path and is not delivered as a result.
- [x] #3 At most one verified reply is accepted per armed consumer (no double delivery).
- [x] #4 During key rotation the verifier accepts replies signed with either provisioned key slot as configured (VC-15 verifier side).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 00:14
---
Implemented in frontend/: JmsHmacVerifier (canonical encoding per 34.7.5.3, constant-time MessageDigest.isEqual, both key slots re-read per reply) and ReplyConsumer (verify before delivery, invalid/flipped MAC discarded into the timeout path, single-delivery CAS). Evidence: ./mvnw -q -pl frontend -am test EXIT=0; a 12-check harness in frontend/target (verified reply delivered once, invalid MAC and flipped error flag stay PENDING, both rotation slots accepted, second reply does not overwrite the first) EXIT=0. Note: no Prover unit test exists in the worktree for this task; the harness was used as evidence and left in frontend/target (gitignored).
---
<!-- COMMENTS:END -->
