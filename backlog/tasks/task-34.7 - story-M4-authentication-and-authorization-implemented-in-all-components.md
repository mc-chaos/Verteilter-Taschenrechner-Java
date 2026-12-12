---
id: TASK-34.7
title: '[story] M4 authentication and authorization implemented in all components'
status: To Do
assignee: []
created_date: '2026-12-12 15:38'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 41000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the implementation of M4 in all components.

Content: IdP in compose, TLS with step-ca and dev CA, authentication and authorization in WebUI and frontend and backend and operator services and the OTLP endpoint, service-to-service included; multi-user history with a schema change; automated tests.

Facts:
- step-ca runs as its own container (smallstep) with JWK provisioner without ACME and short-lived leaf certificates (about 24 h); renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- Users/roles per the human: Admin, User1, User2.
- The history is today global (ORDER BY id DESC LIMIT 10, FR-18) and becomes per-user.
- IdP candidate: Kanidm as a small alternative to Keycloak; the ADR decides.
- No assignee: the work spans the write areas of smith and warden and prover.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every component rejects unauthenticated requests and service-to-service calls authenticate
- [ ] #2 Role checks are enforced in WebUI and frontend and backend and operator services and OTLP endpoint
- [ ] #3 The step-ca container issues leaf certificates and nginx terminates TLS on port 8443
- [ ] #4 The IdP runs in compose and the WebUI login uses it
- [ ] #5 Each user sees only their own history
- [ ] #6 Automated tests cover authentication and authorization and per-user history
<!-- AC:END -->
