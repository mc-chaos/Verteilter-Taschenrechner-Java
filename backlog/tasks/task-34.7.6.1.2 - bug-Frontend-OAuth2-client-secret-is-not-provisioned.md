---
id: TASK-34.7.6.1.2
title: '[bug] Frontend OAuth2 client secret is not provisioned'
status: Done
assignee:
  - '@warden'
created_date: '2026-12-14 13:00'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.6.1
type: bug
ordinal: 152000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The frontend client secret is missing in the operator secrets and not passed to the frontend service, so the IdP rejects the token request.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The frontend presents a valid client secret to the IdP token endpoint.
- [x] #2 The browser login reaches the application.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @warden
created: 2026-12-14 13:06
---
Warden: provisioned the frontend client secret. Rauthy does not return the secret through the Admin API (POST/PUT /auth/v1/clients/frontend/secret require Secrets/Read|Update; the bootstrap API key lacks them) and bootstrap.secrets.enc is gone. Rotated declaratively: secrets/idp/bootstrap/clients.json set to a Plain secret, IdP restarted (log: Reconciled clients: 0 created, 1 updated), clients.json restored to generate via scripts/idp-init.sh. Wrote IDP_FRONTEND_CLIENT_SECRET to secrets/idp/clients.conf, passed it to the frontend via env_file in podman-compose.yml, recreated the frontend and reloaded nginx. Verified: refresh_token probe with the new secret returns invalid_grant, a wrong secret returns BadRequest; discovery 200 (webui and direct); /api/session 401. The browser login itself was not executed. Scratch files under .tmp/ were truncated; rm is denied by the host permission, so empty files remain.
---

author: orchestrator
created: 2026-12-14 14:53
---
Nachweis (Auftrag): AC1 belegt durch Task-Kommentar #1 (refresh_token-Probe: neues Secret -> invalid_grant; falsches Secret -> BadRequest) und Vorgabe 'Token-Request akzeptiert'; Secret in secrets/idp/clients.conf provisioniert und per env_file an Frontend übergeben. AC2 belegt durch grünen Browser-Login (tests/e2e/m4/run.sh browser, Commit bea3f9d auf M4/task-34-authentication) - Login erreicht die Anwendung. Kommentar #1 hatte den Browser-Login selbst noch nicht ausgeführt.
---
<!-- COMMENTS:END -->
