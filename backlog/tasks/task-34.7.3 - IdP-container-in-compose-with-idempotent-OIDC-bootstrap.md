---
id: TASK-34.7.3
title: IdP container in compose with idempotent OIDC bootstrap
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.3.1
  - TASK-34.7.3.2
  - TASK-34.7.3.3
parent_task_id: TASK-34.7
type: feature
ordinal: 55000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: run the IdP chosen in the ADR as a hardened container in `podman-compose.yml` with an issuer URL matching the public HTTPS entry point; create the admin and user roles and the users admin and user1 and user2 and one client per workload through a declarative bootstrap with reconcile; provide a confidential frontend client with enforced PKCE for the WebUI and no separate public WebUI client (the static WebUI holds no client secret), and client_credentials clients with smallest scope and own audience for the services and the cleanup job; the cleanup client holds no write right on the user assignment; take secrets from environment variables or unversioned read-only files.

Out of scope: nginx OIDC paths (TASK-34.7.4); Java changes (TASK-34.7.5).

Container task: implementation happens in the subtasks TASK-34.7.3.1 TASK-34.7.3.2 and TASK-34.7.3.3. This parent task is done when all its subtasks are done.

Order: container task, the implementation order is carried by its subtasks.
Dependencies: none of its own, it depends on all of its subtasks (TASK-34.7.3.1, TASK-34.7.3.2, TASK-34.7.3.3).
Executing role: none, it is a container.
Write area: none, the write areas are carried by its subtasks.
Proof: the container is done when all of its subtasks are done (TASK-34.7.3.1, TASK-34.7.3.2, TASK-34.7.3.3).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The IdP starts and its discovery document is reachable under the public issuer URL with the matching issuer value.
- [ ] #2 A second bootstrap run reports zero created entries and zero updated entries.
- [ ] #3 Every workload owns a separate client with its own audience and smallest scope.
- [ ] #4 The cleanup client cannot write the user assignment.
- [ ] #5 Bootstrap and client secrets are mounted read-only and appear neither in the repository nor in the image.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12: D5. Implement the admin API bootstrap that sets allowed_resources on the frontend client idempotently and without credentials in the repository or the image, under invariant I7. Evidence: ADR-010:91-109, ADR-012:143-151, comment in TASK-34.4.8.
---

author: orchestrator
created: 2026-12-13 14:44
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Duties routed to the provisioning task. (1) S8: implement the failure propagation and the retry semantics decided in 34.6. (2) S10: set the IdP-side session and refresh lifetimes decided in 34.6. (3) VC-15: key rotation of the shared JMS secret without an outage window, with two key slots. (4) VC-8: idempotence of the admin API bootstrap. (5) VC-H1 and F8: retention aborts before the first deletion when the configured admin sub is missing or cannot be verified against the IdP admin identity. (6) Provision the MAC key with at least 256 bit under I7 and NFR-29.
---

author: orchestrator
created: 2026-12-14 14:53
---
Container geschlossen: alle Subtasks Done (TASK-34.7.3.1, TASK-34.7.3.2, TASK-34.7.3.3).
---
<!-- COMMENTS:END -->
