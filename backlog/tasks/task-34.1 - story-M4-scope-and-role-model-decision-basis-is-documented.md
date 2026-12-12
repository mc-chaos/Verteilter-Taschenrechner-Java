---
id: TASK-34.1
title: '[story] M4 scope and role model decision basis is documented'
status: To Do
assignee:
  - governance
created_date: '2026-12-12 15:38'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 35000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: a rough concept that serves as the decision basis for M4, derived from the clarification talk with the human.

Content: scope and affected components (WebUI, frontend, backend, operator services, OTLP endpoint), role model, IdP candidates, TLS variant and open questions.

Binding facts:
- Every component authenticates, service-to-service included.
- Multi-user is intended; the history is today global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- The IdP runs in compose and its login page is accepted.
- Users/roles per the human: Admin, User1, User2. To clarify here: are these three users or three roles, and does Admin see the history of all users?
- TLS decision of the human: step-ca as its own container (smallstep), JWK provisioner without ACME, short-lived leaf certificates (about 24 h), renewal via 'step ca renew --daemon --exec "nginx -s reload"' inside the webui container; nginx remains the TLS terminator; port 8443 instead of 443 because of cap_drop: ALL.
- IdP candidate: Kanidm as a small alternative to Keycloak; evaluation still running, results flow into PDR and ADR.
- E2E: browser login and API tests with a token.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Scope names every component that must authenticate including the OTLP endpoint and the operator services
- [ ] #2 Role model lists Admin and User1 and User2 and states whether they are users or roles
- [ ] #3 IdP candidates are compared and a recommendation is named
- [ ] #4 TLS variant step-ca with dev CA and port 8443 is recorded
- [ ] #5 Open questions are listed with an owner and a decision date
<!-- AC:END -->
