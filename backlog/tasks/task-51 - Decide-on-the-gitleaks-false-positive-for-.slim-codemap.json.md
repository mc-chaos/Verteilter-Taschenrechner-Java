---
id: TASK-51
title: Decide on the gitleaks false positive for .slim/codemap.json
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 15:56'
updated_date: '2026-12-13 16:20'
labels: []
milestone: m-5
dependencies: []
type: task
ordinal: 110000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The pre-commit secret scan reports a generic-api-key in .slim/codemap.json line 56 - it is a file hash, not a secret. The codemap commit TASK-49 is blocked until this is decided. Options: a narrow path allowlist for .slim/codemap.json in the gitleaks configuration or a fingerprint entry in .gitleaksignore.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The human decides between a path allowlist and a fingerprint ignore
- [ ] #2 The codemap commit TASK-49 is unblocked afterwards
<!-- AC:END -->
