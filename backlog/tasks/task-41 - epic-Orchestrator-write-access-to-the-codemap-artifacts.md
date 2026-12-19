---
id: TASK-41
title: '[epic] Orchestrator write access to the codemap artifacts'
status: Done
assignee: []
created_date: '2026-12-13 14:03'
updated_date: '2026-12-13 15:45'
labels: []
milestone: m-5
dependencies: []
priority: high
type: task
ordinal: 91000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The orchestrator must be able to run create codemap and update the generated codemap files. The permission change spans the host configuration, the role hook, the role table and the rule text.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The orchestrator may write codemap.md / */codemap.md / **/codemap.md / .slim/codemap.json in host config and hook
- [ ] #2 The role table in docs/workflow.md names the same paths
- [ ] #3 AGENTS.md names the exception and docs/ describes create codemap
<!-- AC:END -->
