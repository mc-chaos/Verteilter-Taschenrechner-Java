---
id: TASK-40.2
title: OTLP pipeline for traces / metrics / logs
status: In Progress
assignee:
  - warden
created_date: '2026-12-13 11:50'
updated_date: '2026-12-18 14:07'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: feature
ordinal: 77000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The collector must receive and export all three signals so that the acceptance can inspect traces / metrics / logs in otel-tui.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The collector configuration defines receivers and exporters for traces / metrics / logs
- [x] #2 The services reach the collector through nginx under /otlp/ only
- [ ] #3 otel-tui shows traces / metrics / logs from the compose stack
- [ ] #4 A restart of the stack keeps the pipeline working
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: fast-generic
created: 2026-12-18 14:07
---
PR #90 merged (judge vote fc72e9b committed). Judge: AC1/AC2 passed; AC3 (otel-tui shows traces/metrics/logs) and AC4 (restart keeps pipeline working) remain open – runtime compose stack is currently unhealthy (idp, step-ca; secrets missing in main checkout). Collector config validated (yamllint, yaml.safe_load, otelcol-contrib 0.167 validate).
---
<!-- COMMENTS:END -->
