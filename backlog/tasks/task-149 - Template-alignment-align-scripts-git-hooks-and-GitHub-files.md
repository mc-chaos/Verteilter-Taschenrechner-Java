---
id: TASK-149
title: 'Template alignment: align scripts, git hooks and GitHub files'
status: To Do
assignee: []
created_date: '2026-12-28T12:22:05Z'
labels: []
dependencies: []
priority: high
type: chore
ordinal: 264000
workflow_history:
  - at: '2026-12-28T12:22:05Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Alignment with _tpl_Project (2026-12-28). Missing scripts: scripts/backlog-hygiene.sh, scripts/check-docs.sh, scripts/skills-review-check.sh, scripts/lib/project-start-checks.sh. Differing scripts: doctor.sh, clean-tmp.sh, normalize-markdown.sh. Hooks: pre-commit/070-project-start and 080-backlog-worktree are missing; 070-prevent-main-commit corresponds to the template's 090-main-commit-guard (different name); role-write-scope lives in commit-msg/020 instead of pre-commit/060. Missing files: .github/copilot-instructions.md, .cursorrules.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Missing scripts adopted or omitted with a documented project-specific reason
- [ ] #2 Hooks checked against the template and aligned (main guard naming, project-start, backlog-worktree)
- [ ] #3 GitHub files (.github/copilot-instructions.md, .cursorrules) added; PR template naming verified
- [ ] #4 Docs (hook table, quality.md) and CHANGELOG updated, gates green
<!-- AC:END -->
