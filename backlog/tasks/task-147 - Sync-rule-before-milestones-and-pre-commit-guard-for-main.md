---
id: TASK-147
title: Sync rule before milestones and pre-commit guard for main
status: Done
assignee: []
created_date: '2026-12-28T12:03:53Z'
updated_date: '2026-12-28T12:26:38Z'
field_updated_at:
  status: '2026-12-28T12:26:38.506Z'
  content: '2026-12-28T12:26:38.507Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 262000
workflow_history:
  - at: '2026-12-28T12:03:53Z'
    status: To Do
  - at: '2026-12-28T12:26:38Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3, 4, 5, 6]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Ticket E2-2026-12-28-SYNC-REGEL: document that local main is synced with origin/main regularly and as a mandatory checkpoint before starting a new milestone (git fetch origin && git rev-list --left-right --count origin/main...main must be 0 0); the requirement of human approval for pushes is dropped (push is part of the normal workflow, direct pushes to main stay forbidden). Add a local pre-commit hook that rejects direct commits on main while allowing merge commits (MERGE_HEAD), cover it with a bats test, and update docs/CHANGELOG.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 AGENTS.md section 1 and docs/workflow.md document the sync rule, the milestone checkpoint and push as normal workflow without human approval, while direct pushes to main stay forbidden.
- [x] #2 New hook under .githooks/hooks/pre-commit/ rejects direct commits on main and allows git merge commits (MERGE_HEAD).
- [x] #3 bats test covers direct commit on main (rejected), merge commit (allowed) and feature branch commit (allowed).
- [x] #4 docs/quality.md and CHANGELOG.md updated.
- [x] #5 Current sync check documented: git fetch origin && git rev-list --left-right --count origin/main...main; diverge resolved via branch+PR and git pull --ff-only.
- [x] #6 PR merged to main, worktree and branch cleaned up.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T12:26:38Z

---

Done via PR #132 (merge 409a6a6; commits 2e0e66f warden, 7d34dad governance, e6bb909 orchestrator). Hook 070-prevent-main-commit + bats 4/4 green, shellcheck/bash -n green. Sync count before 4 0, after ff-only 0 0. E2-2026-12-28-SYNC-REGEL report sent to opencode-slim-test.

---
<!-- COMMENTS:END -->
