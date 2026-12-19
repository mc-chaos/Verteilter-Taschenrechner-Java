---
id: TASK-34.7.5.2
title: Backend SOAP validation
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:22'
updated_date: '2026-12-13 23:52'
labels: []
dependencies:
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.5
type: feature
ordinal: 125000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 1 of 7 within 34.7.5 (can start after 34.7.3.2; parallel to 34.7.5.5 and 34.7.6.1).

Dependencies: TASK-34.7.3.2 (bootstrap/clients/audiences ready).

Executing role: smith.

Write area: backend/ only.

Result: pre-dispatch bearer validation for SOAP with audience backend and required sub; owner derived from the exchanged token (not from request); BE-AUD-NEG; management port isolated.

Proof: VC-3 (BE-AUD-NEG) VC-4 (SOAP carrier receiving-side validation only; token exchange/attachment is TASK-34.7.5.6) VC-12 (backend part) VC-13 (backend part).

Verification conditions: VC-3 (BE-AUD-NEG) VC-4 (receiving-side validation only; see TASK-34.7.5.6) VC-12 VC-13. JMS signing is 34.7.5.3.

This task contributes to VC-2 on the receiving side by validating exp/lifetime of presented tokens; exchange-token lifetime/provisioning is owned by TASK-34.7.5.6 and service-token lifetime/acquisition is owned by TASK-34.7.5.7.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Backend rejects SOAP requests without a valid bearer token and accepts only tokens with iss matching the public issuer and exp valid and audience backend and typ at+jwt and a present sub claim.
- [x] #2 Owner identity is derived from the validated token sub and never from request input (pre-dispatch).
- [x] #3 A token with wrong audience or wrong typ or an id_token used as bearer is rejected (BE-AUD-NEG).
- [x] #4 Management/actuator endpoints run on a separate management port not exposed through nginx (backend part of VC-12) and the validator replacement is in place (VC-13); hand-written /health controllers are aligned with the secured health/management-port behavior (design section 10 point 3).
<!-- AC:END -->
