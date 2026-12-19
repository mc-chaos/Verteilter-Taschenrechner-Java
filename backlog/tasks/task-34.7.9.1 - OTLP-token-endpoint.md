---
id: TASK-34.7.9.1
title: OTLP token endpoint
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:25'
updated_date: '2026-12-14 08:40'
labels: []
dependencies:
  - TASK-34.7.6.1
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.9
type: feature
ordinal: 131000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 1 of 3 within 34.7.9 (after 34.7.6.1 session exists; before 34.7.6.2 uses it).

Dependencies: TASK-34.7.6.1 (authenticated BFF session). TASK-34.7.3.2 (bootstrap/clients/audiences ready).

Executing role: smith.

Write area: frontend/ only.

Result: frontend OTLP-token endpoint performs exchange mint with section 3 rate bounds (max 1 token per 30 s and max 30 tokens per rolling hour per authenticated session); excess returns HTTP 429 with generic error and no token; minted token has audience otlp-collector only and 300 s lifetime; endpoint enforces audience inspection half of VC-16.

Proof: VC-9 (mint half) VC-16 (endpoint half / FE-OTLP-NEG boundary respected) mint bound returns HTTP 429 beyond section 3. S11 (mint rate bound implemented).

Verification conditions: VC-9 (mint half) VC-16 (endpoint half) S11 (flooding bound at mint).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Authenticated session can obtain a short-lived OTLP token (300 s) with audience otlp-collector only; token is never the API access token.
- [x] #2 Mint endpoint enforces at most 1 token per 30 s and at most 30 tokens per rolling hour per authenticated session; excess requests return HTTP 429 with a generic error and no token.
- [x] #3 Endpoint rejects or does not mint tokens for wrong audience context and satisfies the FE-OTLP-NEG / VC-16 endpoint-side check.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 08:40
---
Implemented POST /api/otlp-token in frontend/: BFF-session-bound RFC 8693 exchange for audience otlp-collector, audience/lifetime/expiry inspection (VC-16 endpoint half, VC-2 lifetime half), token != API access token, and per-session mint bound of 1/30 s and 30/rolling hour returning HTTP 429 with a generic error and no token (S11). Focused proof: OtlpMintRateLimiterTest (3), OtlpTokenInspectorTest (5), OtlpTokenServiceTest (7), OtlpTokenWebTest (5) - all green; full frontend suite 107 tests, 0 failures. A live mint against the running IdP was not executed: the idp container is unhealthy and no user access token/session is available in this lane; the exchange is covered by the mocked endpoint and service tests.
---
<!-- COMMENTS:END -->
