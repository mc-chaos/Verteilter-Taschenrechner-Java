---
id: TASK-149
title: 'Template alignment: align scripts, git hooks and GitHub files'
status: Done
assignee: []
created_date: '2026-12-28T12:22:05Z'
updated_date: '2026-12-28T14:46:52Z'
field_updated_at:
  status: '2026-12-28T14:46:52.620Z'
  content: '2026-12-28T14:46:52.620Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 264000
workflow_history:
  - at: '2026-12-28T12:22:05Z'
    status: To Do
  - at: '2026-12-28T13:29:44Z'
    from: To Do
    status: In Progress
    checked: {ac: [1, 2, 4]}
  - at: '2026-12-28T14:46:52Z'
    from: In Progress
    status: Done
    checked: {ac: [3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Alignment with _tpl_Project (2026-12-28). Missing scripts: scripts/backlog-hygiene.sh, scripts/check-docs.sh, scripts/skills-review-check.sh, scripts/lib/project-start-checks.sh. Differing scripts: doctor.sh, clean-tmp.sh, normalize-markdown.sh. Hooks: pre-commit/070-project-start and 080-backlog-worktree are missing; 070-prevent-main-commit corresponds to the template's 090-main-commit-guard (different name); role-write-scope lives in commit-msg/020 instead of pre-commit/060. Missing files: .github/copilot-instructions.md, .cursorrules.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Missing scripts adopted or omitted with a documented project-specific reason
- [x] #2 Hooks checked against the template and aligned (main guard naming, project-start, backlog-worktree)
- [x] #3 GitHub files (.github/copilot-instructions.md, .cursorrules) added; PR template naming verified
- [x] #4 Docs (hook table, quality.md) and CHANGELOG updated, gates green
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T13:29:44Z

---

Partial completion via PR #136 (merge e9a004f; commits 00cb3ef warden, 9baaada governance, d7044c2 merge, 90fd7f3 SC2337 fix, 107098c DevSkim fix). AC1: scripts backlog-hygiene.sh, check-docs.sh, skills-review-check.sh, lib/project-start-checks.sh adopted; doctor extended; clean-tmp/normalize reviewed as superset. AC2: hooks aligned (070-prevent-main-commit -> 090-main-commit-guard, new 070-project-start, 080-backlog-worktree; role-write-scope stays commit-msg/020 with documented reason; uv hooks omitted Java/Maven). AC4: docs/quality.md, docs/workflow.md, CHANGELOG updated; gates green (bats 15/15, shellcheck, check-docs). OPEN AC3: PR template naming verified (pull_request_template.md), but .github/copilot-instructions.md and .cursorrules not added — blocked by host permission/role assignment pending human approval (TASK-152). Also hook 050-markdown-links .agents exclusion fixed in PR #137.

---

author: orchestrator
created: 2026-12-28T14:46:52Z

---

TASK-149 AC3 completed via PR #142 (merge bf8317e; commits b13f044 governance workflow table, 4c36b13 warden hook+opencode.jsonc+files, 4854a77 governance docs/CHANGELOG). Express human approval TASK-152 B obtained 2026-12-28 before implementation. Order table -> hook -> host permissions: docs/workflow.md section 7 assigns .cursorrules to warden; .githooks/hooks/commit-msg/020-role-write-scope warden paths include .cursorrules; opencode.jsonc warden edit/write allows for .cursorrules, .github/** (effective after * deny), worktrees/**/.cursorrules, worktrees/**/.github/**; .github/copilot-instructions.md and .cursorrules added (English, point to AGENTS.md). Validation: check-docs --strict (574 links), markdownlint, shellcheck, bash -n, JSONC parse, bats role-write-scope 10/10 green; PR checks green. Reload gate: host permission change effective only after host reload; no runtime claim.

---
<!-- COMMENTS:END -->
