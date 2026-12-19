---
id: TASK-72
title: '[bug] A transient idp error destroys the bff session'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-15 20:33'
labels:
  - bug
  - m4
  - auth
dependencies: []
ordinal: 187000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. In BffSessionService.java (lines 108-111) any refresh error invalidates the session; only invalid_grant should invalidate.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-15 20:33
---
Test gate: ./mvnw -pl frontend test 151/151 green. Judge: PASS. Review (paladin): PASS, F1/F2 fixed (JSON error field, 400+401), F3 tests added. Docs: CHANGELOG entry. Merged via PR 52, commit 857cdf5.
---
<!-- COMMENTS:END -->
