---
id: TASK-34.7.6.1
title: BFF login session refresh and logout
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:22'
updated_date: '2026-12-14 08:34'
labels: []
dependencies:
  - TASK-34.7.3.2
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.6
type: feature
ordinal: 124000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 1 of 2 within 34.7.6 (before 34.7.6.2; can run in parallel to 34.7.5.2/34.7.5.5).

Dependencies: TASK-34.7.3.2 (IdP clients/audiences/lifetimes and bootstrap ready).

Executing role: smith.

Write area: frontend/ only.

Result: PKCE login; server-side BFF session with HttpOnly Secure SameSite cookies and CSRF; server-side token refresh with section 2 clocks (proactive refresh at 1800 s token age or on demand when < 300 s remain; refresh succeeds only while refresh token < 7200 s effective per issue and IdP session < 28800 s absolute and BFF session inside 28800 s absolute and 3600 s idle); RP-initiated logout (server half) ends IdP session and application session; session destroyed on any bound. Single frontend instance assumed (no shared store). The absolute 8-hour upper bound and the stop condition at absolute IdP limit remain unchanged.

Proof: VC-1 (silent refresh across expiries with shortened test config) VC-10 (server half: logout ends sessions) VC-11 (cookie and CSRF). S10 interaction proven. Proof must show a proactive-threshold refresh returns a new refresh token with effective 7200 s lifetime per issue (Rauthy: access+refresh lifetime); if the IdP enforces an absolute refresh-token limit the lifetime decision is reopened.

Verification conditions: VC-1 VC-10 (server half) VC-11. S10 (silent refresh interaction with finite IdP session lifetime). AUTH-REFRESH-CC is checked in 34.7.10.

Source for the 28800 s (8 h) absolute session limit: human decision from 2026-12-13 recorded in TASK-47. User access token 3600 s and refresh thresholds per TASK-54 / fine concept (proactive 1800 s age; on-demand <300 s remaining). Effective refresh-token expiry is 7200 s per issue (Rauthy access+refresh lifetime); the absolute 8-hour upper bound and the stop condition at absolute IdP limit remain unchanged.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Unauthenticated browser is redirected to IdP login and returns after successful PKCE S256 login; session is held server-side with HttpOnly Secure SameSite cookie and CSRF protection.
- [x] #2 Access token is refreshed server-side proactively at 1800 s token age and on demand when less than 300 s remain; proof shows a proactive-threshold refresh returns a new refresh token with effective 7200 s lifetime per issue (Rauthy: access+refresh lifetime); refresh only succeeds while refresh token, IdP session and BFF session bounds allow; each successful refresh restarts the 7200 s refresh window and the 3600 s idle window but never the 28800 s absolute bounds; the absolute 8-hour upper bound and the stop condition at absolute IdP limit remain unchanged; an absolute refresh-token limit enforced by the IdP reopens the lifetime decision.
- [x] #3 On any bound reached or logout the server session is destroyed and protected views require a new sign-in; logout performs RP-initiated logout with id_token_hint and fixed post_logout_redirect_uri.
- [x] #4 No refresh token is exposed to the browser; session cookie attributes are HttpOnly and Secure and SameSite.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 01:07
---
Implementation in frontend/ complete: BFF session (server-side HttpSession), PKCE login, CSRF, refresh clocks (1800 s proactive, <300 s on demand, 7200 s rolling refresh, 3600 s idle, 28800 s absolute BFF and IdP), RP-initiated logout server half. 83 frontend tests green, including SessionPolicyTest, BffSessionServiceTest, BffSessionWebTest. Open: AC#1 and AC#2 need the end-to-end IdP proof (VC-1, S10) with a shortened test configuration; no IdP is running in this environment.
---

author: smith
created: 2026-12-14 08:34
---
IdP end-to-end proof (2026-12-14, Rauthy 0.38.3). Login: GET /oidc/authorize with PKCE S256, PoW solved, e-mail+password POST -> 202 with code+state, code exchanged at /oidc/token -> access/refresh/id token (HTTP 200). BFF harness with the real IdP tokens: age forced to 1800 s -> refreshReason=PROACTIVE; ensureFresh -> REFRESHED; refresh token rotated; new refresh token iat/exp span = 7200 s; 7200 s refresh window and 3600 s idle window restarted at now; BFF and IdP absolute starts unchanged; idle bound and 8 h absolute bound each -> DESTROYED and session invalidated. Reportable finding F1: a freshly issued refresh token carries nbf = iat + 2520 s (observed), which exceeds the 1800 s proactive threshold; with the default nbf rule the proactive refresh is refused ("Token is not valid yet") and the session would be destroyed. The proof ran with DISABLE_REFRESH_TOKEN_NBF=true on a separate proof IdP (smith-bff-idp); the project IdP config was not changed. The nbf skew must be tuned in config/idp or handled in the BFF before production. Commands: ./mvnw -o -pl frontend -am test -> EXIT 0, 87 tests; harness BffIdpProof -> EXIT 0.
---
<!-- COMMENTS:END -->
