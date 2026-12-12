---
id: TASK-34
title: '[epic] M4 Authentication and authorization for all components'
status: To Do
assignee: []
created_date: '2026-12-12 15:37'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
  - docs/architecture.md
type: task
ordinal: 34000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: every component (WebUI, frontend, backend, operator services and the OTLP endpoint) authenticates and authorizes its callers, service-to-service included. Authorization follows a role model. The system supports real multi-user operation with a per-user history. The IdP runs in the compose setup and the login page of the IdP is accepted. Local TLS runs via a dedicated dev CA.

Context and binding facts:
- Every component authenticates — service-to-service included (WebUI, frontend, backend, operator services, OTLP endpoint).
- Multi-user is intended. The history is currently global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- The IdP runs in compose; the login page of the IdP is accepted.
- Authentication and authorization both. Users/roles per the human: Admin, User1, User2. Open for story 1: whether these are three users or three roles and whether Admin sees the history of all users.
- TLS decision of the human: step-ca as its own container (smallstep), JWK provisioner without ACME, short-lived leaf certificates (about 24 h), renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- IdP candidate: Kanidm as a small alternative to Keycloak; the evaluation is still running and flows into PDR and ADR, not into the structure.
- E2E: both — browser login and API tests with a token.
- The human explicitly approved the start of M4 although M1 through M3 are formally still active in the backlog (exception from the milestone order).
- Cleanup of worktrees, old branches and milestone closures is explicitly not part of this milestone; another session handles it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every component — WebUI, frontend, backend, operator services and OTLP endpoint — rejects unauthenticated requests and service-to-service calls authenticate as well
- [ ] #2 Authorization follows a documented role model and is enforced in every component
- [ ] #3 Multiple users work in parallel and each user sees only the history assigned to them
- [ ] #4 An IdP runs in the compose setup and the WebUI login is backed by it
- [ ] #5 Local TLS is terminated with leaf certificates issued by a dedicated dev CA
- [ ] #6 All eight stories are complete and their results are proven
<!-- AC:END -->
