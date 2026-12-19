---
id: TASK-69
title: '[bug] Role-change detection treats unreadable tokens as unchanged'
status: Done
assignee: []
created_date: '2026-12-15 15:04'
updated_date: '2026-12-15 20:05'
labels:
  - bug
  - m4
  - auth
dependencies: []
ordinal: 184000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. In BffSessionService.rolesChanged unreadable or opaque/JWE tokens are treated as unchanged (fail-open) which can keep stale roles.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-15 20:05
---
Test gate: ./mvnw -pl frontend test 143/143 green. Judge: CONDITIONAL, F1 (issuer test fixture) fixed. Review (paladin): PASS, F1 (empty payload NPE) fixed, F2 documented. Docs: CHANGELOG entry by chronicler. Merged via PR 51, commit 446c236.
---
<!-- COMMENTS:END -->
