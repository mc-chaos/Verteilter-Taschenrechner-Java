---
id: TASK-34.2
title: '[story] PDR records multi-user operation with roles and per-user history'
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
documentation:
  - docs/pdr/
parent_task_id: TASK-34
type: task
ordinal: 36000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: a product decision record for M4 that decides multi-user operation.

Content: real multi-user operation, role model with Admin and User1 and User2, per-user history and the login page of the IdP as the accepted product decision.

Facts:
- Multi-user is intended by the human.
- The history is today global (ORDER BY id DESC LIMIT 10, FR-18) and needs a per-user assignment plus a schema change.
- The IdP runs in compose; the login page of the IdP is accepted.
- Open from story 1: whether Admin and User1 and User2 are three users or three roles and whether Admin sees the history of all users.
- The decision on the IdP candidate (Keycloak or Kanidm) belongs to the ADR; this PDR decides the product behaviour.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A PDR under docs/pdr/ records multi-user operation as the product decision
- [ ] #2 The role model with Admin and User1 and User2 is decided
- [ ] #3 Per-user history is decided and the global history is named as replaced
- [ ] #4 The login page of the IdP is accepted as the product decision
- [ ] #5 The PDR names the triggering task ID back
<!-- AC:END -->
