---
id: TASK-34.7.9.3
title: Collector audience consistency
status: Done
assignee:
  - '@warden'
created_date: '2026-12-13 16:25'
updated_date: '2026-12-14 14:32'
labels: []
dependencies:
  - TASK-34.7.8
  - TASK-34.7.3.1
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.9
type: feature
ordinal: 133000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 3 of 3 within 34.7.9 (after 34.7.8 and 34.7.3.1).

Dependencies: TASK-34.7.8 (collector auth extension configured). TASK-34.7.3.1 (IdP/client audience values declared).

Executing role: warden.

Write area: config/ only (collector config).

Result: collector configuration keeps audience otlp-collector consistent with minted tokens; no scope enforced for OTLP audience token.

Proof: VC-9 (collector half): valid-audience export accepted; wrong-audience export dropped with accepted-spans delta zero. VC-7 support (token type/audience consistency as configured).

Verification conditions: VC-9 (collector half) VC-7 (collector-side token/audience/type consistency as applicable).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Collector configuration accepts tokens with audience otlp-collector and rejects/drops tokens with wrong audience with accepted-spans delta zero.
- [x] #2 Collector does not require a scope for the OTLP browser token (audience-only check as decided).
- [x] #3 Audience value in collector config matches the minted token audience from 34.7.9.1/34.7.3.1.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-14 14:32
---
Verified 2026-12-14 in worktree M4/task-34-authentication (no commit). Collector config unchanged: it already matched the minted token. IDP_ISSUER=https://localhost:8443/auth/v1/ equals the discovery issuer; OTLP_AUDIENCE=otlp-collector; IDP_JWKS_URL path /auth/v1/oidc/certs equals discovery jwks_uri (host idp is the in-network address by design); IDP_ROOT_CA is the step-ca root and the IdP TLS chain verifies against it (root + intermediate). Proof (Robot scratch suite, Send API Request, metric otelcol_receiver_accepted_spans): OTLP token minted with the same RFC 8693 exchange as the BFF (aud [frontend, otlp-collector]) -> HTTP 200, accepted-spans delta +1; 'not-a-jwt' -> HTTP 401, delta 0; backend AT (wrong audience) -> HTTP 401, delta 0. No scope is configured on the collector extension and none is enforced (audience-only). Finding F1, outside config/: POST /api/otlp-token returns HTTP 502 because OtlpTokenService.hasOnlyAudience requires aud == [otlp-collector], while the IdP issues aud [frontend, otlp-collector]. That belongs to TASK-34.7.9.1 (smith). The literal id_token rejection was already proven in TASK-34.7.8 (id_token aud frontend -> 401, delta 0).
---
<!-- COMMENTS:END -->
