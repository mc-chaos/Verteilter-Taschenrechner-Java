---
id: TASK-157
title: Update project-manager-backlog skill to backlog CLI 2.0.4 (Workroot TASK-5)
status: Done
assignee: []
created_date: '2026-12-28T20:15:45Z'
updated_date: '2026-12-28T20:21:57Z'
field_updated_at:
  status: '2026-12-28T20:21:57.189Z'
  content: '2026-12-28T20:21:54.169Z'
labels: []
dependencies: []
modified_files:
  - .agents/skills/project-manager-backlog/SKILL.md
  - CHANGELOG.md
  - docs/skills-review.md
priority: medium
type: chore
ordinal: 282000
workflow_history:
  - at: '2026-12-28T20:15:46Z'
    status: To Do
  - at: '2026-12-28T20:15:50Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T20:21:54Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-28T20:21:57Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Workroot TASK-5: the project-manager-backlog skill was updated in the workroot and _tpl_Project main ee06eb6 to the backlog CLI 2.0.4 instructions (record placement, search/filter/paging/JSON/flow/statistics, task creation/execution/finalization, records lifecycle, corrected doc edit and multiline quoting, wrapper section scripts/backlog.sh). The project copy must be aligned with _tpl_Project without losing project-specific rules.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 SKILL.md matches _tpl_Project main ee06eb6 and retains the scripts/backlog.sh wrapper section
- [x] #2 CHANGELOG.md and docs/skills-review.md record the skill update
- [x] #3 Checks green; PR merged; main synced 0 0; worktree cleaned up; task Done
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Create a worktree branch from synced main.
2. Governance updates .agents/skills/project-manager-backlog/SKILL.md from _tpl_Project main ee06eb6 and records the change in CHANGELOG.md and docs/skills-review.md.
3. Warden aligns the skills-lock.json license field to MIT.
4. Validate markdownlint and check-docs; role commits; PR checks; merge; cleanup; sync 0 0; set task Done.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T20:21:54Z

---

Done via PR #152 (merge 1039aaa; commit 7b1f7aa governance). SKILL.md is identical to _tpl_Project main ee06eb6 (diff -q exit 0; 578 lines; wrapper section scripts/backlog.sh preserved; prior no-comma --ac rule covered by the new guideline). CHANGELOG.md and docs/skills-review.md record the refresh; skills-lock.json stays unchanged because the local skill has computedHash null. Evidence: markdownlint on CHANGELOG/docs/skills-review exit 0 (SKILL.md has inherited MD013/MD041 from _tpl source; CI markdownlint excludes .agents/**); check-docs --strict exit 0 (564 links); ./mvnw -B -ntp verify exit 0 (contract 21, backend 5, frontend 5); PR checks green; main synced 0 0; worktree removed; remote branch gone. Finding: warden host permission for skills-lock.json lacks edit allow (role table grants the path); no permission change requested, human approval would be required before implementation.

---
<!-- COMMENTS:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Aligned .agents/skills/project-manager-backlog/SKILL.md with _tpl_Project main ee06eb6 (backlog CLI 2.0.4 guidance and scripts/backlog.sh wrapper), recorded the refresh in CHANGELOG and skills-review. Verified by diff, docs checks and Maven verify; PR #152 merged, main synced 0 0. Follow-up: warden host edit permission for skills-lock.json is missing and needs prior human approval if the license field should be aligned later.
<!-- SECTION:FINAL_SUMMARY:END -->
