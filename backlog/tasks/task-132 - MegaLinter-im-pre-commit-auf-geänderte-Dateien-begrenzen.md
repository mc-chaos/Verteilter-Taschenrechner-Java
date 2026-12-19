---
id: TASK-132
title: MegaLinter im pre-commit auf geänderte Dateien begrenzen
status: Done
assignee: []
created_date: '2026-12-19 12:44'
updated_date: '2026-12-19 12:58'
labels: []
dependencies: []
priority: high
type: bug
ordinal: 247000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
.megalinter.yaml sets VALIDATE_ALL_CODEBASE: true, so `megalinter run --runtimes auto` in pre-commit 010-lint-and-format lints the whole codebase instead of the staged files - contradicting the hook's own comment 'Only staged files are checked'. With megalinter installed (~/.local/bin/megalinter) every commit is blocked by pre-existing findings (544 editorconfig errors in 81 files, 19 shfmt, 1 prettier). Fix: VALIDATE_ALL_CODEBASE: false (lint changed files only) and make sure the changed-file findings are clean for a test commit. Check whether CI (.github/workflows) runs MegaLinter too and that the change does not weaken CI.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 VALIDATE_ALL_CODEBASE is false in .megalinter.yaml.
- [ ] #2 A commit in a worktree passes the MegaLinter block of 010-lint-and-format (proof).
- [ ] #3 CI usage of MegaLinter (if any) is checked and not weakened.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-19 12:58
---
Fix gemergt: PR #114 (Merge-Commit 9d961a7). VALIDATE_ALL_CODEBASE false + MEGALINTER_FILES_TO_LINT auf die gestagten Dateien; CI nutzt MegaLinter nicht.
---
<!-- COMMENTS:END -->
