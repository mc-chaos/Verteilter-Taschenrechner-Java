---
id: TASK-57
title: Decide the H2 enforcement gap for the frontend calculation role
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 22:31'
updated_date: '2026-12-18 18:30'
labels: []
dependencies: []
type: task
ordinal: 141000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-34.7.3.3 found that H2 2.5.252 cannot enforce the fine concept rule that the frontend calculation role writes calculation timeouts only through a procedure (no direct INSERT or UPDATE): H2 has no EXECUTE privilege, no column privileges, and aliases run with the caller rights. The enforceable boundary is implemented instead (no DELETE, trigger, owner and correlation binding). Decide: (a) accept and document the deviation, (b) change the database, (c) change the privilege split. Also decide whether TASK-34.7.7.1 (schema) should be pulled forward because TASK-34.7.3.3 depends on it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Decision recorded in the task
- [x] #2 Fine concept or ADR updated accordingly
- [x] #3 TASK-34.7.3.3 unblocked
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-13 22:40
---
Decision: (a) accept and document the deviation. H2 2.5.252 cannot enforce procedure-only writes (no EXECUTE privilege, no column privileges, aliases run with caller rights); the enforceable boundary (no DELETE, trigger, owner/correlation binding) is accepted and documented.
---

author: Mensch
created: 2026-12-18 18:30
---
Human confirmed: close as Done. The decision remains (a) accept and document the deviation.
---
<!-- COMMENTS:END -->
