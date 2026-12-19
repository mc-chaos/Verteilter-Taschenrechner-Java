---
id: TASK-42.1
title: >-
  Add SECURITY.md to the governance write authority in the hook and the host
  config
status: Done
assignee:
  - warden
created_date: '2026-12-13 14:19'
updated_date: '2026-12-19 09:58'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-42
type: chore
ordinal: 96000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The commit-msg role hook and the host permission config must allow governance to maintain SECURITY.md.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The hook accepts SECURITY.md for Role: governance and still rejects it for every other role
- [x] #2 The host config allows governance edit and write on SECURITY.md and worktrees/**/SECURITY.md
- [x] #3 The bats hook tests stay green
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-19 09:58
---
Umsetzung gemergt: PR #111 (Merge-Commit 0cc498b). Host-Config: governance darf edit/write nur auf SECURITY.md und worktrees/**/SECURITY.md, alles andere bleibt verboten. Hook enthält SECURITY.md bereits, tests/unit/role-write-scope.bats 10/10 grün.
---
<!-- COMMENTS:END -->
