---
id: TASK-40.8
title: nginx performance metrics endpoint
status: To Do
assignee:
  - smith
created_date: '2026-12-13 11:51'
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
- [ ] #1 nginx exposes its performance counters (stub_status) on an internal endpoint that is not reachable from outside
- [ ] #2 The endpoint and its purpose are documented in services/webui
<!-- AC:END -->
