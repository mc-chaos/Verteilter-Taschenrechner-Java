---
id: TASK-34.4.8
title: Spike proves token exchange that preserves sub with the candidate IdP
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 21:39'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.4
type: spike
ordinal: 73000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Der Spike belegt oder widerlegt, dass der Kandidaten-IdP in der gepinnten Version einen Token-Austausch anbietet, bei dem das ausgetauschte Token den `sub`-Anspruch des Nutzers behält und die Backend-Audience trägt. Der Kandidat und die gepinnte Version stehen in `docs/concept-authentication.md` im Worktree `worktrees/M4/task-34-authentication`. Die bisherigen Spike-Belege stehen in den Tasks 34.1.1.3 und 34.1.1.4. Schlägt der Nachweis fehl, muss die Entscheidung in TASK-34.4.3 vor der IdP-Entscheidung in TASK-34.4.1 neu getroffen werden.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The candidate IdP is started in the pinned version and reached through the local TLS entry point
- [x] #2 A token exchange request from a frontend client is accepted or refused with the exact error documented
- [x] #3 The exchanged token carries the sub claim of the original user token
- [x] #4 The exchanged token carries the backend audience and typ at+jwt and is verifiable offline via JWKS
- [x] #5 The spike proves that the IdP rejects a service token without sub at its userinfo endpoint. The product read path is not in scope of this spike. Rejection on the product read path is anchored in Story 34.7.
- [x] #6 All containers networks volumes ports and scratch files are removed afterwards
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-12 21:58
---
Spike TASK-34.4.8 - token exchange with preserved sub at Rauthy 0.38.3

Verdict: YES. Rauthy 0.38.3 performs an RFC 8693 token exchange that keeps the user's `sub` and issues a token with the backend audience.

Setup: Rauthy 0.38.3 (ghcr.io/sebadob/rauthy:0.38.3) behind nginx 1.27-alpine on https://localhost:19443, upstream `proxy_ssl_verify on` against a local throwaway CA trust anchor (the real step-ca is Story 34.7). Only discovery, /oidc/token, /oidc/certs and /oidc/userinfo are exposed; /auth/v1/users returns HTTP 403. Clients: frontend (confidential, password + token-exchange, RS256) and backend (client_credentials). Roles/users from bootstrap JSON.

AC1: discovery through the TLS entry point: HTTP 200, issuer https://localhost:19443/auth/v1/; grant_types_supported contains urn:ietf:params:oauth:grant-type:token-exchange.

AC2: password grant -> HTTP 200 (user token: aud=frontend, sub=MFzx..., roles=[user], JOSE header typ at+jwt). Exchange POST /oidc/token with grant_type=urn:ietf:params:oauth:grant-type:token-exchange, subject_token=<user token>, subject_token_type=urn:ietf:params:oauth:token-type:access_token, audience=backend -> HTTP 200, issued_token_type=urn:ietf:params:oauth:token-type:access_token. Refusal case: audience=unknown-service -> HTTP 400, error=invalid_target.

AC3: exchanged token sub=MFzx... equals the sub of the subject token.

AC4: exchanged token aud=["frontend","backend"], JOSE header typ=at+jwt (payload typ=Bearer, Rauthy convention). Offline verification: PyJWT RS256 against the saved JWKS with audience=backend and issuer=https://localhost:19443/auth/v1/ succeeds while the Rauthy container is stopped.

AC5: client_credentials token has sub=null. GET /oidc/userinfo with it -> HTTP 400, {"error":"BadRequest","message":"Not a user token"}. Exchanging that token also succeeds (HTTP 200) but the result keeps sub=null, and userinfo rejects it with the same 400. The exchange therefore does not guarantee sub; a user read path must reject a missing sub.

Configuration finding: the bootstrap Client type of Rauthy 0.38.3 has no allowed_resources/default_aud field, so the audience allow-list cannot be set by bootstrap JSON. It was set once through the admin API (bootstrap API key, PUT /auth/v1/clients/frontend, allowed_resources=["backend"]); the temporary nginx location for that call was removed again. Without allowed_resources an exchange with an audience fails with invalid_target; without an audience it succeeds but keeps aud=frontend.

AC6: containers, network, volume and scratch directory removed; git status is clean.

Consequence for TASK-34.4.3: the decided token exchange at the frontend is feasible with Rauthy; the backend must still require `sub` on user paths.
---
<!-- COMMENTS:END -->
