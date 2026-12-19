---
id: TASK-53
title: Add regression tests for the role-write-scope hook
status: Done
assignee:
  - prover
created_date: '2026-12-13 16:24'
updated_date: '2026-12-13 17:48'
labels: []
milestone: m-5
dependencies: []
type: task
ordinal: 130000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The role-write-scope hook has no test coverage in tests/unit/autohook.bats - the pathname-expansion bug slipped through. Cover the trailer parsing and the path matching (allowed and rejected paths per role, including nested codemap paths).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 tests/unit/autohook.bats covers role-write-scope
- [ ] #2 A nested codemap path and a rejected path are both asserted
<!-- AC:END -->
