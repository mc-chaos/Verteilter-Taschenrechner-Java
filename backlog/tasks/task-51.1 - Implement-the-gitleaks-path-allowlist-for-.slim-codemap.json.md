---
id: TASK-51.1
title: Implement the gitleaks path allowlist for .slim/codemap.json
status: Done
assignee:
  - warden
created_date: '2026-12-13 16:10'
updated_date: '2026-12-13 16:20'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-51
type: chore
ordinal: 111000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The human chose the path allowlist. The gitleaks false positive on the hash in .slim/codemap.json must be allowlisted without weakening the scan for other paths.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A gitleaks config under .githooks/ allowlists only .slim/codemap.json
- [ ] #2 The secret scan hook uses that config for the local and the podman invocation
- [ ] #3 A control run proves that a test secret is still detected
<!-- AC:END -->
