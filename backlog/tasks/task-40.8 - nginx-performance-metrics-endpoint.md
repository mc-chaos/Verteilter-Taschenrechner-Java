---
id: TASK-40.8
title: nginx performance metrics endpoint
status: Done
assignee:
  - smith
created_date: '2026-12-13 11:51'
updated_date: '2026-12-19 01:02'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: feature
ordinal: 83000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
nginx must expose its performance counters so that the collector can export them.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 nginx exposes its performance counters (stub_status) on an internal endpoint that is not reachable from outside
- [x] #2 The endpoint and its purpose are documented in services/webui
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 01:02
---
Merged via PR #98 (16a020c). stub_status on the internal 8081 listener (not published), documented in services/webui; tests/unit/nginx-metrics.bats 2/2 green.
---
<!-- COMMENTS:END -->
