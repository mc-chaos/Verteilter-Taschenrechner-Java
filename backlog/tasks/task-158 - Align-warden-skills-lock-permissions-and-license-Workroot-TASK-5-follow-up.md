---
id: TASK-158
title: Align warden skills-lock permissions and license (Workroot TASK-5 follow-up)
status: Done
assignee: []
created_date: '2026-12-28T20:28:22Z'
updated_date: '2026-12-28T20:32:49Z'
field_updated_at:
  status: '2026-12-28T20:32:49.885Z'
  content: '2026-12-28T20:32:44.845Z'
labels: []
dependencies: []
modified_files:
  - opencode.jsonc
  - CHANGELOG.md
  - docs/agents.md
priority: medium
type: chore
ordinal: 283000
workflow_history:
  - at: '2026-12-28T20:28:22Z'
    status: To Do
  - at: '2026-12-28T20:28:26Z'
    from: To Do
    status: In Progress
  - at: '2026-12-28T20:32:44Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-28T20:32:49Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Workroot TASK-5 follow-up with human approval 2026-12-28: _tpl_Project allows warden edit/write on skills-lock.json and worktrees/**/skills-lock.json; the Java project opencode.jsonc is missing these four allow rules, so warden cannot maintain the license field. Align the warden block in opencode.jsonc and let warden align skills-lock.json license to MIT where permission allows; reload gate applies to runtime effect.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 opencode.jsonc warden block has edit and write allow rules for skills-lock.json and worktrees/**/skills-lock.json before the closing _tpl_Project denies; JSONC parses and effective simulation proves allow; other roles and rules unchanged
- [x] #2 skills-lock.json license for project-manager-backlog is aligned to MIT by warden if host permission allows; otherwise the attempt and reload-gate blocker are documented
- [x] #3 CHANGELOG updated; PR green merged; main synced 0 0; worktree cleaned up; task Done
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Create worktree branch M7/task-158-warden-skills-lock-permission from synced main 75587fe.
2. Warden adds four allow rules (edit/write for skills-lock.json and worktrees/**/skills-lock.json) to the warden block in opencode.jsonc before the closing _tpl_Project denies; JSONC parse and effective-permission simulation verify allow and unchanged other roles.
3. Warden attempts to align project-manager-backlog license in skills-lock.json to MIT; if host permission still denies, record the attempt and reload gate.
4. Governance updates CHANGELOG/docs as needed; validation, role commits, PR checks, merge, cleanup, sync 0 0, task Done.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T20:32:44Z

---

Done via PR #154 (merge 90e69a5; commits 4cc807e warden opencode.jsonc, a3c861e governance docs). opencode.jsonc warden block now has four edit/write allow rules for skills-lock.json and worktrees/**/skills-lock.json before the closing _tpl_Project rules (human approval 2026-12-28 via Workroot). Evidence: JSONC parse OK; effective simulation allow for warden edit/write skills-lock.json and worktrees/M7/x/skills-lock.json, deny still on _tpl_Project, prover unchanged deny, rule counts warden 4 and all other roles 0; markdownlint CHANGELOG/docs/agents exit 0; check-docs --strict exit 0 (564 links); ./mvnw -B -ntp verify exit 0 (contract 21, backend 5, frontend 5); PR checks green; main synced 0 0; worktree removed. Reload gate: rules take effect only after confirmed host reload; the warden edit attempt on skills-lock.json was still host-denied, so the project-manager-backlog license field remains unbekannt and is documented as pending reload; no runtime claim.

---
<!-- COMMENTS:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Aligned warden host permissions for skills-lock.json and worktree paths with the role table and _tpl_Project, documented reload gate and pending license alignment. Verified by JSONC parse, effective-permission simulation, docs checks and Maven verify; PR #154 merged, main synced 0 0. Follow-up: after confirmed host reload warden can align the project-manager-backlog license in skills-lock.json to MIT.
<!-- SECTION:FINAL_SUMMARY:END -->
