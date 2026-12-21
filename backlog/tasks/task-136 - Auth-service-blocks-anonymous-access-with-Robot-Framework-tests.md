---
id: TASK-136
title: Auth service blocks anonymous access with Robot Framework tests
status: To Do
assignee: []
created_date: '2026-12-21 20:29'
labels: []
milestone: m-6
dependencies: []
references:
  - docs/SPECS.md
  - docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md
type: feature
ordinal: 251000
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
