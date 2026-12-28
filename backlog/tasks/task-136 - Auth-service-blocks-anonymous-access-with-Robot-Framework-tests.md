---
id: TASK-136
title: Auth service blocks anonymous access with Robot Framework tests
status: Done
assignee: []
created_date: '2026-12-21T20:29:00Z'
updated_date: '2026-12-28T19:59:00Z'
field_updated_at:
  status: '2026-12-28T19:59:00.000Z'
  content: '2026-12-28T19:59:00.000Z'
labels: []
milestone: m-6
dependencies: []
references:
  - docs/SPECS.md
  - docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md
type: feature
ordinal: 251000
workflow_history:
  - at: '2026-12-28T19:59:00Z'
    from: To Do
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Directive of the human (2026-12-21): the authentication service blocks anonymous access to the calculator. Earlier decisions (anonymous calculator and auth later) are overridden by the directive; PDR ADR and SPECS are updated accordingly. Robot Framework tests cover the five required cases.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Login works: a valid user can sign in and use the calculator
- [ ] #2 Without login no access to the calculator is possible
- [ ] #3 Logout works and ends the session
- [ ] #4 After logout a login with another user is possible
- [ ] #5 History is cleanly separated per user with no mixing of results
- [ ] #6 PDR ADR and SPECS are updated to record the mandatory authentication
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T19:58:59Z

---

Superseded and cancelled under Restart v2 (Workroot TASK-2, human decision 2026-12-28 via TASK-155): milestone m-6 Replace SOAP with gRPC is cancelled/superseded. This task was never executed; docs/adr/ADR-016-replace-soap-with-grpc.md does not exist. Any still-valid authentication requirement remains in docs/SPECS.md and docs/pdr/PDR-001 and will be re-planned in M7. Closed with status Done per project convention for superseded tasks (TASK-50 option A).

---
<!-- COMMENTS:END -->
