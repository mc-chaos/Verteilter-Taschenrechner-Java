---
id: TASK-41.1
title: >-
  Grant the orchestrator codemap write access in the host config and the role
  hook
status: Done
assignee:
  - warden
created_date: '2026-12-13 14:03'
updated_date: '2026-12-13 15:45'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-41
type: chore
ordinal: 92000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Widen the orchestrator edit / write / apply_patch permissions by codemap.md / */codemap.md / **/codemap.md / .slim/codemap.json and allow the same paths for Role: orchestrator in the commit-msg hook.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The orchestrator block allows edit / write / apply_patch on codemap.md / */codemap.md / **/codemap.md / .slim/codemap.json
- [ ] #2 The hook accepts a Role: orchestrator commit that touches only AGENTS.md and these codemap paths
- [ ] #3 The hook still rejects any other path for Role: orchestrator
- [ ] #4 The JSON stays valid and the hook bats tests stay green
<!-- AC:END -->
