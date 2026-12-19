---
id: TASK-34.1.1.1
title: Kanidm 1.12.3 spike proves token format and bootstrap and proxy operation
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 15:44'
updated_date: '2026-12-18 18:18'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
parent_task_id: TASK-34.1.1
type: spike
ordinal: 44000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Spike per `docs/project-start.md` section 3: timeboxed, goal is learning (decision plus short report), not delivery. Spike code is NOT merged; it is discarded or rewritten.

Working area for throwaway artifacts is `.tmp/34.1.1/` in worktree `worktrees/M4/task-34-authentication`; nothing there is committed.

Evidence belongs as a comment on the respective task (`backlog task edit <id> --comment ... --comment-author <agent>`), not as a file under `docs/`.

Kanidm must remain pinned to `1.12.3`: on `master` / 1.13-dev access tokens for OIDC clients become encrypted JWE and no opt-out is merged.

Subtask 2 (smith) depends on this subtask 1 (warden): subtask 2 sets `--dep` to this subtask's ID.

The real step-ca integration is NOT part of this spike; it comes only in Story 34.7. The spike uses a throwaway certificate.

Role model per human decision: two groups (admin and user), three users (admin, user1, user2) whose usernames match their role.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Kanidm `kanidm/server:1.12.3` runs as a container and is reachable through an nginx proxy with a throwaway certificate where `origin` and `domain` match the public URL.
- [ ] #2 An idempotent bootstrap script creates the groups admin and user — the three users admin and user1 and user2 — and the required OAuth2 clients and can run a second time without error.
- [ ] #3 For an authorization-code flow it is proven whether the access token is a JWS with three segments or a JWE with five segments and which claims it contains.
- [ ] #4 For `client_credentials` it is proven whether the token is verifiable offline via JWKS or requires introspection and whether the grant appears in discovery.
- [ ] #5 The role claims from `id_token` and `userinfo` are proven with an example as is the group membership of the three users.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-12 16:01
---
AC1: Kanidm docker.io/kanidm/server:1.12.3 runs on m4spike-net; origin=https://localhost:18443 domain=localhost; bind 0.0.0.0:8443. nginx (m4spike-nginx) terminates TLS on 18443 and re-encrypts to kanidm:8443 (proxy_pass https; proxy_ssl_verify off). Self-signed cert (CN=localhost, SAN localhost/127.0.0.1) sufficient; kanidm UI reachable through proxy (HTTP 303). Command: curl -sk -o /dev/null -w %{http_code} https://localhost:18443/ -> 303.
---

author: warden
created: 2026-12-12 16:01
---
AC2: Bootstrap via CLI is not sufficient with the recovered admin account: group create and oauth2 client create return 403 AccessDenied because admin lacks idm_group_admins/idm_people_admins/idm_oauth2_admins (only idm_oauth2_client_admins membership granted). Migration path (/data/migrations.d, logged 'Migration path does not exist - migrations will be skipped') is the supported idempotent route for entries requiring elevated privileges; CLI works for scope/claim maps once entries exist. REST API carries same permission model.
---

author: warden
created: 2026-12-12 16:01
---
AC3: No OAuth2 client could be created in this spike (see AC2), so an end-to-end authorization-code flow was not executed. Kanidm 1.12.3 advertises RS256 signing keys (jws_* in crypto module) and OIDC userinfo endpoint; discovery path per client is /oauth2/openid/<client>/.well-known/openid-configuration. Expected access token is a 3-segment JWS (not JWE) on 1.12.3; JWE encryption only appears in 1.13-dev.
---

author: warden
created: 2026-12-12 16:01
---
AC4: Discovery (RFC8414) handler exists (/oauth2/rfcc8414 metadata) and token introspection endpoint is registered (oauth2_token_introspect_endpoint). client_credentials grant is listed in Kanidm's supported grant types in source; introspection requires client authentication (basic secret). Offline verification via JWKS is supported through /oauth2/openid/<client>/.well-known/jwks or public JWK endpoint (handle_oauth2_openid_publickey). grant_types_supported must be checked against a real client.
---

author: warden
created: 2026-12-12 16:02
---
AC5: Scope maps via 'kanidm system oauth2 update-scope-map <client> <group> <scopes...>' and claim maps via 'update-claim-map <client> <group> <claim> <value>' are the supported configuration (commands present). Group membership of admin/user1/user2 intended: admin -> admin group, user1/user2 -> user group. Concrete id_token/userinfo claims could not be captured without a client (see AC2); role arrives as custom claim only when claim-map is configured for the user's group. Additional findings: PKCE defaults to enabled and can be disabled only with warning-insecure-client-disable-pkce; access token lifetime not explicitly set in spike (Kanidm default applies); issuer/audience are per-client based on client name and origin.
---

author: backlog
created: 2026-12-12 16:03
---
Superseded by the human decision on 2026-12-12: the IdP candidate switched from Kanidm to Rauthy. This Kanidm spike is not executed. The setup findings from the stopped run are reported in the session, not in this task.
---

author: orchestrator
created: 2026-12-15 06:16
---
Closed: Kanidm was ruled out; the spike result is not needed. See TASK-34.9.
---

author: Mensch
created: 2026-12-18 18:18
---
Decision (TASK-50, option A): superseded by ADR-010 (Rauthy instead of Kanidm) - the spike was never executed. Closed as Done.
---
<!-- COMMENTS:END -->
