---
id: TASK-145
title: Fix commitlint for Dependabot commit bodies
status: Done
assignee: []
created_date: '2026-12-28T11:45:07Z'
updated_date: '2026-12-28T12:26:28Z'
field_updated_at:
  status: '2026-12-28T12:26:28.987Z'
  content: '2026-12-28T12:26:28.987Z'
labels: []
dependencies: []
priority: high
type: bug
ordinal: 260000
workflow_history:
  - at: '2026-12-28T11:45:08Z'
    status: To Do
  - at: '2026-12-28T12:26:28Z'
    from: To Do
    status: Done
    checked: {ac: [1, 2, 3, 4, 5]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Dependabot PRs #119, #121, #122, #123 and #124 fail the Commitlint workflow because Dependabot-generated commit bodies contain lines longer than 100 characters (body-max-line-length). The PRs are otherwise green. Root cause: external Dependabot commit messages cannot satisfy the local body line length rule. Fix: ignore Dependabot commits in the commitlint configuration while keeping Conventional Commit checks for all project commits.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Commitlint configuration ignores Dependabot commits (Signed-off-by: dependabot[bot]) and still enforces rules for normal commits.
- [x] #2 Commitlint workflow uses the updated config and passes on a normal commit and on a Dependabot PR rerun.
- [x] #3 CHANGELOG.md records the change.
- [x] #4 PR merged to main and branch/worktree cleaned up.
- [x] #5 Dependabot PRs #119, #121, #122, #123, #124 pass Commitlint after rerun.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T12:26:28Z

---

Done via PR #131 (merge 29373ad). Commits 874f6fa (warden), e249bd2 (governance). Commitlint config config/commitlintrc.mjs ignores Signed-off-by: dependabot[bot] commits; node check + ignores test passed; Dependabot PRs #121/#122/#123 passed Commitlint after rerun/recreate; #119/#120/#124 merged, #121-#123 superseded by PR #133 (TASK-146).

---
<!-- COMMENTS:END -->
