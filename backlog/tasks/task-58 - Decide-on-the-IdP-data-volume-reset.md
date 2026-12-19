---
id: TASK-58
title: Decide on the IdP data volume reset
status: Done
assignee:
  - Mensch
created_date: '2026-12-14 01:07'
updated_date: '2026-12-18 18:42'
labels: []
dependencies: []
ordinal: 142000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The IdP data volume no longer contains bootstrap.secrets.enc, so the admin API key cannot be extracted (rauthy bootstrap get fails). The bootstrap reconcile therefore cannot set the backend client audience, and TASK-34.7.5.7 cannot obtain a real service token. Everything in the IdP is declarative (bootstrap templates via scripts/idp-init.sh), so a reset of the IdP data volume and a fresh bootstrap would regenerate it, but it is destructive and needs approval. Alternative: restore bootstrap.secrets.enc from a backup if one exists. Also note: secrets/idp/clients.conf needs IDP_BACKEND_CLIENT_SECRET from Rauthy after the reset.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Decision recorded in the task
- [x] #2 IdP admin API key available again
- [x] #3 TASK-34.7.5.7 unblocked
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-14 07:56
---
Decision: (A) reset the IdP data volume and bootstrap fresh.
---

author: warden
created: 2026-12-14 08:00
---
Evidence 2026-12-14 after the approved Option A reset of the idp-data volume (worktree worktrees/M4/task-34-authentication; H2 volume untouched).

- AC2: Admin API GET /auth/v1/users and /auth/v1/clients with the extracted API key: HTTP 200. scripts/idp-admin-key.sh wrote a fresh key.
- AC3: backend client_credentials token: HTTP 200. With resource=operator-service: HTTP 200, aud [backend, operator-service], scope operator:invoke. That is the token TASK-34.7.5.7 needs.
- Clients: frontend allowed_resources [backend, otlp-collector]; backend [operator-service]. Users admin@example.com, user1@example.com, user2@example.com exist.
- secrets/idp/clients.conf now holds the backend client secret matching the volume; a client_credentials mint returns HTTP 200 without aead error.
Status of this task not changed (owner: human).
---

author: Mensch
created: 2026-12-18 18:42
---
Human confirmed: close as Done. Decision remains (A) reset the IdP data volume and bootstrap fresh; the evidence (admin API key, backend token, TASK-34.7.5.7 unblocked) is in comment #2.
---
<!-- COMMENTS:END -->
