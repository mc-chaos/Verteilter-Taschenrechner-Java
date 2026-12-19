---
id: TASK-34.7.3.1
title: IdP container and declarative bootstrap
status: Done
assignee:
  - '@warden'
created_date: '2026-12-13 16:19'
updated_date: '2026-12-14 14:19'
labels: []
dependencies:
  - TASK-34.7.2
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.3
type: feature
ordinal: 55500
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 1 of 3 within 34.7.3 (first; 34.7.3.2 depends on the running IdP and declared clients).

Dependencies: TASK-34.7.2 (TLS entry point available). No other 34.7.3 subtask is a prerequisite.

Executing role: warden.

Write area: config/ and podman-compose.yml (and compose/idp config files under config/ as needed; no Java code).

Result: pinned IdP runs in compose with a defined container healthcheck; declarative clients users and roles are bootstrapped with RS256 per client and the section 2 lifetimes (user access token 3600 s; rolling refresh token with effective 7200 s expiry per issue, Rauthy access+refresh lifetime instead of nominal 3600 s; exchanged backend token 300 s; backend service token 300 s; cleanup service token 300 s; browser OTLP token 300 s; IdP session absolute 28800 s). Per-client and per-grant lifetimes are configured where the IdP supports them; rolling refresh behaviour is configured where supported. Frontend renewal thresholds (proactive 1800 s age; on-demand <300 s remaining; renewed refresh token with effective 7200 s lifetime per issue; stop at absolute IdP bound) are configured/expected by the fine concept and proven in TASK-34.7.6.1 and TASK-34.7.10.2. The absolute 8-hour upper bound and the stop condition at absolute IdP limit remain unchanged.

Proof: discovery reachable under the public issuer; IdP healthcheck is defined and reports healthy (service_healthy) for dependency gating; section 2 lifetimes observable on issued tokens; second bootstrap run reports zero created and zero updated.

Verification conditions: VC-2 (lifetime values configured). S10 (numeric lifetimes set on IdP clients). Feeds VC-8 and the client/audience preconditions for 34.7.5/34.7.6/34.7.9. Healthcheck prerequisite for TASK-34.7.3.2 service_healthy dependency.

Source for the 28800 s (8 h) absolute session limit: human decision from 2026-12-13 recorded in TASK-47. User access token 3600 s per human decision Option A (TASK-54, 2026-12-13).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Pinned IdP container starts in compose with a defined healthcheck that reaches healthy state and the discovery document is reachable under the public issuer URL with the matching issuer value.
- [x] #2 Declarative bootstrap creates the admin and user1 and user2 users and roles and one client per workload with RS256 per client and the section 2 lifetimes (user access token 3600 s; other tokens 300 s as specified; rolling refresh with effective 7200 s expiry per issue, Rauthy access+refresh lifetime; IdP session absolute 28800 s); the cleanup client cannot write the user assignment. The absolute 8-hour upper bound and the stop condition at absolute IdP limit remain unchanged.
- [x] #3 A second bootstrap run reports zero created entries and zero updated entries (idempotent).
- [x] #4 Per-client RS256 and section 2 token/session lifetimes are observable on issued tokens or in client configuration (including user access token issued with 3600 s lifetime and IdP session bounds); frontend renewal behavior is proven in TASK-34.7.6.1 and TASK-34.7.10.2.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-13 21:08
---
Implementation in worktree M4/task-34-authentication; not committed (host permission). Changed: config/idp/rauthy.cfg, config/idp/bootstrap/{roles,groups,scopes,users,clients}.json.tpl, config/idp/README.md, scripts/idp-init.sh, podman-compose.yml (idp service, idp-data volume).

Proof, all commands with exit status:
- podman-compose config: exit 0.
- podman-compose up -d idp: exit 0; podman inspect: health=healthy.
- discovery inside calc-net (wget): exit 0, issuer https://localhost:8443/auth/v1/ matches pub_url.
- restart then logs: 'Reconciled groups/roles/scopes/clients: 0 created, 0 updated' (AC3).
- client_credentials tokens: operator-service, cleanup-job, backend each RS256, 300 s, own audience; operator scope operator:invoke.
- user login (test-only bootstrap copy with password flow): access token 3600 s, RS256, audience frontend, roles [user]; refresh rotated with a fresh 3600 s access token; refresh expiry reset on each rotation.
- rauthy validate-config on config/idp/rauthy.cfg: exit 0.

Open (task stays In Progress):
- AC1: discovery through the public https URL needs the nginx OIDC paths of TASK-34.7.4; proven at the IdP with the matching issuer value.
- AC2/AC4: the 28800 s IdP session bound is configured ([lifetimes] session_lifetime, session_timeout 3600) but its enforcement is proven in TASK-34.7.6.1; exchanged and browser OTLP 300 s tokens are proven in TASK-34.7.5/34.7.6.

Findings for the following lanes:
- Rauthy rejects a dot in scope names, so operator:invoke is used instead of the design value operator.invoke; docs and the Java operator services must use the same value.
- Rauthy 0.38.3 has no per-client refresh lifetime; the global 3600 s applies, but the stored refresh-token expiry was observed as access lifetime plus refresh lifetime (7200 s), rolling on rotation.
- The pinned Rauthy image is distroless with no HTTP client, so the compose healthcheck uses the shipped binary (validate-config); HTTP readiness is proven by the gated bootstrap job of TASK-34.7.3.2.
- Fresh refresh tokens carry nbf, so an immediate refresh is refused; the half-life refresh of the frontend fits this rule.

Details: config/idp/README.md.
---

author: warden
created: 2026-12-13 21:41
---
TLS upstream for TASK-34.7.4 fixed. The IdP now serves HTTPS on 8443 only: config/idp/rauthy.cfg uses scheme https, port_https 8443, no port_http, and [tls] generate_self_signed = false. New idempotent scripts/idp-tls-init.sh issues a 24 h step-ca leaf with SAN idp and localhost into secrets/idp/tls (unversioned, I7), mounted read-only at /app/tls; podman-compose.yml mounts it and exposes 8443. Changed: config/idp/rauthy.cfg, config/idp/README.md, scripts/idp-tls-init.sh, podman-compose.yml. No commit (host permission).

Proof, exit status:
- podman-compose config: 0.
- IdP restart: log 'starting service ... 0.0.0.0:8443', no 8080 listener; inspect health=healthy.
- From calc-net with step-ca root: wget https://idp:8443/auth/v1/.well-known/openid-configuration -> 0, HTTP/1.1 200, issuer https://localhost:8443/auth/v1/. Without the CA mount -> 1 (certificate verify failed). http://idp:8080 -> 1 (connection refused).
- Public fetch: curl --cacert root_ca https://localhost:8443/auth/v1/.well-known/openid-configuration -> 0, http_code=200, issuer https://localhost:8443/auth/v1/ (AC1 proven; needs the uncommitted smith nginx changes and a rebuilt webui image).

AC1 checked. AC2/AC4 stay open for the IdP session bound enforcement and the exchanged/OTLP token lifetimes (34.7.6, 34.7.5).
---

author: warden
created: 2026-12-13 22:15
---
Session-bound check (AC2/AC4). The IdP session lifetimes are configured and accepted by validate-config: [lifetimes] session_timeout = 3600 s (idle) and session_lifetime = 28800 s (absolute). They are not observable in this session: a password-grant login creates no row in the sessions table (checked in the hiqlite database), so the enforcement cannot be shown without a browser authorization-code flow. AC2 and AC4 stay unchecked. The enforcement is delivered by TASK-34.7.6.1 (VC-1, BFF session plus the absolute IdP bound) and TASK-34.7.10.2 (end-to-end). The 300 s exchanged backend token and browser OTLP token lifetimes are delivered by TASK-34.7.5.6 and TASK-34.7.9.1.
---

author: warden
created: 2026-12-14 08:49
---
AC2 evidence 2026-12-14 after the IdP reset (worktree M4/task-34-authentication):
- Bootstrap clients: frontend (AT 3600 s), backend/operator-service/cleanup-job (AT 300 s each), all RS256; users admin@example.com, user1@example.com, user2@example.com exist.
- cleanup-job client: client_credentials token HTTP 200, typ at+jwt, aud cleanup-job, no sub; it has no admin API key and no roles, so it cannot write the user assignment.
- IdP session bounds: config/idp/rauthy.cfg session_timeout 3600, session_lifetime 28800; enforcement proven in TASK-34.7.6.1 (Done, AC2 checked, real-IdP proof of 3600 s idle and 28800 s absolute).
- Backend token lifetime measured: exp-iat = 300 s.
AC2 checked.

AC4 stays open: the lifetime evidence exists (client configuration and issued tokens; exchange/OTLP 300 s in TASK-34.7.5.6 and TASK-34.7.9.1), but AC4 explicitly names TASK-34.7.10.2 for the frontend renewal behaviour and that task is still To Do. Task stays In Progress.
---

author: warden
created: 2026-12-14 14:19
---
AC4 evidence in the running stack (worktree M4/task-34-authentication; no commit, host permission).

Commands (exit status):
- podman exec idp /app/rauthy validate-config --path /app/config/rauthy.cfg -> 0 (config valid).
- curl https://localhost:8443/auth/v1/.well-known/openid-configuration -> 0, HTTP 200, issuer https://localhost:8443/auth/v1/.
- Admin API GET /auth/v1/clients (inside calc-net, key from the unversioned file) -> 0, HTTP 200: frontend allowed_resources [backend, otlp-collector], backend [operator-service].
- Client config: RS256 for frontend/backend/operator-service/cleanup-job; access_token_lifetime frontend 3600, backend 300, operator-service 300, cleanup-job 300.
- client_credentials tokens: backend RS256 at+jwt 300 s aud backend scope operator:invoke; backend with resource=operator-service 300 s aud [backend, operator-service]; cleanup-job RS256 300 s aud cleanup-job, no sub/roles.
- rauthy.cfg: refresh_token_lifetime 3600 (stored refresh expiry 7200, rolling), session_timeout 3600, session_lifetime 28800; accepted by validate-config.
- Restart reconcile: groups/roles/scopes/clients 0 created, 0 updated.
Frontend renewal behaviour is proven in TASK-34.7.6.1 and TASK-34.7.10.2 (AC text); per TASK-60 the browser AC is dropped, so no browser proof is required here.

Environment note: the idp healthcheck reported unhealthy because the mounted rauthy.cfg carried a stale SELinux MCS label (c353,c920) that did not match the container (c569,c971). After chcon to the container label, validate-config returned 0 and health=healthy; file content unchanged (0644) and the stack served throughout.
---
<!-- COMMENTS:END -->
