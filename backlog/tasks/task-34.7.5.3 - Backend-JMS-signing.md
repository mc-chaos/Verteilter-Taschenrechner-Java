---
id: TASK-34.7.5.3
title: Backend JMS signing
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:23'
updated_date: '2026-12-14 00:06'
labels: []
dependencies:
  - TASK-34.7.5.2
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.5
type: feature
ordinal: 126000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 4 of 7 within 34.7.5 (after 34.7.5.2 fixes the same backend module context; before 34.7.5.4 verifies).

Dependencies: TASK-34.7.5.2 (backend validation in place; same module). TASK-34.7.3.2 (JMS HMAC secret slots / rotation slots provisioned).

Executing role: smith.

Write area: backend/ only.

Result: HMAC-SHA256 canonical encoding over correlation ID and error flag and payload in fixed order; signs with the new key during rotation; constant-time comparison contract documented for verifier compatibility.

Proof: VC-14 (signing half; valid MAC accepted downstream) VC-15 (backend half: signs with new key during rotation).

Verification conditions: VC-14 (signing half) VC-15 (backend half). JMS-MAC-CC is checked in 34.7.10.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Backend signs JMS replies with HMAC-SHA256 over correlation ID and error flag and payload in a fixed canonical UTF-8 encoding with length prefix per field.
- [x] #2 During key rotation the backend signs with the new key slot while both slots remain provisioned (VC-15 backend half).
- [x] #3 A valid MAC produced by the backend is accepted by the verifier path (signing half of VC-14) and the canonical encoding contract is fixed for 34.7.5.4.
<!-- AC:END -->
