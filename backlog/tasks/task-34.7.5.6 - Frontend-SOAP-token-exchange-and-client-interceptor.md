---
id: TASK-34.7.5.6
title: Frontend SOAP token exchange and client interceptor
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 18:07'
updated_date: '2026-12-14 01:54'
labels: []
dependencies:
  - TASK-34.7.6.1
  - TASK-34.7.3.2
parent_task_id: TASK-34.7.5
type: feature
ordinal: 136000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: after TASK-34.7.6.1 (BFF session provides the user token) and after TASK-34.7.3.2 (bootstrap/clients/audiences ready); runs in the frontend lane alongside other 34.7.5 frontend splits.

Dependencies: TASK-34.7.6.1 (BFF login session and access to the user token). TASK-34.7.3.2 (IdP clients/audiences and bootstrap ready).

Executing role: smith.

Write area: frontend/ only.

Result: the frontend performs an OAuth2 token exchange for the user token to obtain a token with audience backend (FR-50) and injects it into the Authorization header of the outgoing SOAP call via a SOAP client interceptor; on exchange failure the call is rejected without fallback (H4).

Proof: VC-2 (exchange-token lifetime/behavior on the calling side) and VC-4 (SOAP carrier implementing side: exchanged token attached to the SOAP call). Negative case: failed or missing exchange yields a rejected call and no SOAP request with the original user token or without bearer token.

Verification conditions: VC-2 (exchange-token side) VC-4 (SOAP carrier implementing side; backend receiving-side validation is TASK-34.7.5.2). H4 (no fallback).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Frontend exchanges the user token for a backend-audience token before each calculator SOAP call and sets the exchanged token as Authorization Bearer on the SOAP request (FR-50).
- [x] #2 If token exchange fails or returns no usable token the SOAP call is rejected with no fallback to the original user token and no unauthenticated call (H4).
- [x] #3 The SOAP client interceptor applies the exchange transparently for calculator SOAP calls and sends only the exchanged backend-audience token on the wire.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 00:34
---
smith: Exchange + SOAP interceptor implemented in frontend/ (TokenExchangeClient, BackendTokenInterceptor, BearerTokenMessageSender, SecurityContextUserTokenProvider) with 14 focused tests. AC#2 and AC#3 proven. AC#1 open: the browser-side user token source is the BFF session (TASK-34.7.6.1, still To Do); only the bearer path is wired. Frontend client secret is not yet provisioned in compose (other lane).
---

author: smith
created: 2026-12-14 01:54
---
smith: AC1 closed against the BFF session (1e16c97). BrowserSessionTokenExchangeTest proves session token -> provider -> exchange -> interceptor (Bearer backend-token only); SoapSessionExchangeWebTest proves /api/calculate with a BFF session reaches the exchange with the session token and without a session returns 401. Full frontend suite: 87 tests green.
---
<!-- COMMENTS:END -->
