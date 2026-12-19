---
id: TASK-48
title: >-
  Decide the retention exemption for a recreated admin account or a second admin
  identity
status: To Do
assignee:
  - '@Mensch'
created_date: '2026-12-13 15:27'
updated_date: '2026-12-13 15:39'
labels: []
milestone: m-4
dependencies: []
type: task
ordinal: 107000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
PDR-001 C4 keeps all entries of the admin in full and the newest ten entries of every other owner. The fine concept keys the exemption on one configured admin subject identifier. Open is what happens when the admin account is recreated and receives a new identifier, or when a second admin identity exists. Option A, recommended: only the single configured admin identifier keeps the exemption; after a recreation retention stops without deleting anything until the configuration is updated, and the former admin rows are then treated as an ordinary owner and capped at ten; a second admin identifier gets no exemption. Option B: the exemption follows the set of admin identities verified against the identity provider at run time, which needs a privileged read and makes the retention job depend on the identity provider. Option C: a transitional double exemption for old and new admin identifiers. Until the decision the abort without deletion applies.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The human selects one option.
- [ ] #2 The selected rule is recorded in the fine concept for per-user retention and in the retention task.
- [ ] #3 The retention job implements the selected rule and the test proves it.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 15:37
---
Entered by the backlog lane on behalf of the orchestrator; records the decision of the human of 2026-12-13. | Verbatim answer of the human: T48: OK. The human confirms option A as recommended: only the single configured admin subject identifier keeps the retention exemption of PDR-001 C4; after a recreation of the admin account retention stops without deleting anything until the configuration is updated, and the former admin rows are then treated as an ordinary owner and capped at ten; a second admin identifier gets no exemption. Remaining work: record the rule in the fine concept for per-user retention, implement it in the retention task and prove it.
---
<!-- COMMENTS:END -->
