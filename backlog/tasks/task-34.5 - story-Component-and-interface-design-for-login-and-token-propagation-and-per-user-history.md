---
id: TASK-34.5
title: >-
  [story] Component and interface design for login and token propagation and
  per-user history
status: To Do
assignee:
  - governance
created_date: '2026-12-12 15:38'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/architecture.md
parent_task_id: TASK-34
type: task
ordinal: 39000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the component and interface design for M4.

Content: login flow, session, token propagation over SOAP and JMS, role checks per component, schema extension for the per-user history and the test design.

Facts:
- Every component authenticates, service-to-service included (WebUI, frontend, backend, operator services, OTLP endpoint).
- Authorization via roles Admin and User1 and User2.
- The history is today global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- TLS terminates at nginx with step-ca leaf certificates on port 8443.
- E2E covers both browser login and API tests with a token.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The login flow through the IdP is described end to end
- [ ] #2 Session handling and token propagation over SOAP and JMS are specified
- [ ] #3 Role checks are specified for every component
- [ ] #4 The schema extension for per-user history is specified
- [ ] #5 The test design names the automated checks for authentication and authorization
<!-- AC:END -->
