---
id: TASK-34.7.5.5
title: Operator services resource server
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:24'
updated_date: '2026-12-14 00:23'
labels: []
dependencies:
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.5
type: feature
ordinal: 128000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 2 of 7 within 34.7.5 (can start after 34.7.3.2; parallel to 34.7.5.2 and 34.7.6.1).

Dependencies: TASK-34.7.3.2 (bootstrap/clients/audiences ready).

Executing role: smith.

Write area: backend/operator-service/ only (shared operator image).

Result: operator services validate bearer tokens with audience operator-service and scope operator:invoke (Rauthy rejects dots in scope names, finding of TASK-34.7.3.1) and assigned azp; OP-AUD-NEG; management port isolated in the shared operator image.

Proof: VC-3 (OP-AUD-NEG) VC-6 (operator authorisation receiving-side validation only; token acquisition/attachment is TASK-34.7.5.7) VC-12 (operator part) VC-13 (operator part).

Verification conditions: VC-3 (OP-AUD-NEG) VC-6 (receiving-side validation only; see TASK-34.7.5.7) VC-12 VC-13.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Operator services reject requests without a valid bearer token and accept only tokens with iss matching the public issuer and exp valid and audience operator-service and typ at+jwt and scope operator:invoke and assigned azp.
- [x] #2 A token with wrong audience or missing scope or wrong azp or wrong typ or an id_token used as bearer is rejected (OP-AUD-NEG / authorization checks).
- [x] #3 Management/actuator endpoints run on a separate management port not exposed through nginx (operator part of VC-12) and the validator replacement is in place (VC-13); hand-written /health controllers are aligned with the secured health/management-port behavior (design section 10 point 3).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 00:23
---
Implemented in worktree M4/task-34-authentication: OperatorJwtValidators (iss/exp, audience operator-service, typ at+jwt, scope operator:invoke, azp backend, no sub check), OperatorSecurityConfig resource server, starter-oauth2-resource-server, health-only management surface on a separate runtime port (8083) and OperatorHealthIndicator. Verified: mvn -pl backend/operator-service -am test -> 10 tests green; validator harness accepted the valid token and rejected wrong audience (OP-AUD-NEG), missing/dot scope, wrong azp, id_token typ JWT, expired and wrong issuer; packaged app: 8083/actuator/health 200, 8082/actuator/health 404, 8082/calculate without token 401. No commit (host permission).
---
<!-- COMMENTS:END -->
