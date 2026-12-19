---
id: TASK-131
title: '050-markdown-links: non-ASCII file names break the lychee call'
status: Done
assignee: []
created_date: '2026-12-19 12:31'
updated_date: '2026-12-19 12:58'
labels: []
dependencies: []
priority: high
type: bug
ordinal: 246000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The pre-commit hook .githooks/hooks/pre-commit/050-markdown-links reads the staged paths with `git diff --cached --name-only` and passes them to lychee. Git quotes non-ASCII paths by default (core.quotePath), so lychee gets e.g. "backlog/tasks/task-130 - ...vertrauensw\\303\\274rdig-auswerten.md" and fails with 'Cannot parse inputs from arguments'. Consequence: a backlog commit containing a non-ASCII file name cannot pass the hook. Fix: read the paths NUL-separated (`git diff --cached --name-only -z --diff-filter=ACMR -- '*.md'` + `mapfile -d ''`) so the raw UTF-8 names are passed; add a test with a non-ASCII file name.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The hook passes raw UTF-8 paths to lychee (no git quoting/escaping).
- [ ] #2 A test with a non-ASCII file name proves the hook no longer fails on it.
- [ ] #3 ASCII file names keep working.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-19 12:58
---
Fix gemergt: PR #115 (Merge-Commit 2c82c5e). Staged paths werden NUL-separiert gelesen, bats-Regressionstest ASCII/non-ASCII, Scratch-Repo-Nachweis.
---
<!-- COMMENTS:END -->
