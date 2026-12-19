---
id: TASK-52
title: Fix the pathname expansion in the role-write-scope hook
status: Done
assignee:
  - warden
created_date: '2026-12-13 16:24'
updated_date: '2026-12-18 09:34'
labels: []
milestone: m-5
dependencies: []
type: task
ordinal: 129000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
In .githooks/hooks/commit-msg/020-role-write-scope the loop `for prefix in $role_paths` expands the glob patterns against the filesystem (e.g. */codemap.md becomes the four existing module paths). Nested package codemaps are therefore rejected for Role: orchestrator and TASK-49 cannot be committed. The patterns must be matched literally.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 No pattern in role_paths is pathname-expanded
- [ ] #2 A nested codemap path is accepted for Role: orchestrator
- [ ] #3 A non-codemap path is still rejected for Role: orchestrator
- [ ] #4 The bats suite stays green
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 09:34
---
Already fixed in the base state (hook uses read -a plus set -f); bats tests/unit/role-write-scope.bats 8/8 pass, shellcheck clean. No change needed – verified in worktree M4/task-52-role-write-scope at 4275363.
---
<!-- COMMENTS:END -->
