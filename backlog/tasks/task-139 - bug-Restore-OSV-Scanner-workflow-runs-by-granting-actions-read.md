---
id: TASK-139
title: '[bug] Restore OSV-Scanner workflow runs by granting actions: read'
status: Done
assignee:
  - warden
created_date: '2026-12-25 21:58'
labels: []
dependencies: []
references:
  - .github/workflows/osv-scanner.yml
type: bug
ordinal: 254000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The workflow .github/workflows/osv-scanner.yml fails on every run with startup_failure and no jobs since at least 2026-12-19. Cause: the caller grants only security-events: write and contents: read in its top-level permissions block, while the called reusable workflows google/osv-scanner-action/.github/workflows/osv-scanner-reusable.yml@32d3cd482bdadfb38b186c0ad1b031902d55d932 (v2.7.1) and osv-scanner-reusable-pr.yml@32d3cd482bdadfb38b186c0ad1b031902d55d932 additionally require actions: read. Fix: add actions: read to the permissions block of .github/workflows/osv-scanner.yml. Evidence: gh run view 51672137458 reports status completed, conclusion startup_failure and jobs []. Responsible role: warden (.github/).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The permissions block of .github/workflows/osv-scanner.yml contains actions: read alongside security-events: write and contents: read.
- [x] #2 After the fix the OSV-Scanner workflow starts without startup_failure on push or pull_request and finishes successfully (green).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-26 02:00
---
Nachweis: PR #125 (M5/task-139-osv-scanner-actions-read) gemergt, Merge-Commit 0c4b377. Fix: actions: read im permissions-Block von .github/workflows/osv-scanner.yml. OSV-Scanner Push-Lauf auf main 51880185127 (Commit b9d2664) = success (scan-scheduled grün).
---
<!-- COMMENTS:END -->
