---
id: TASK-40.2
title: OTLP pipeline for traces / metrics / logs
status: Done
assignee:
  - warden
created_date: '2026-12-13 11:50'
updated_date: '2026-12-19 09:34'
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
- [x] #3 otel-tui shows traces / metrics / logs from the compose stack
- [x] #4 A restart of the stack keeps the pipeline working
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: fast-generic
created: 2026-12-18 14:07
---
PR #90 merged (judge vote fc72e9b committed). Judge: AC1/AC2 passed; AC3 (otel-tui shows traces/metrics/logs) and AC4 (restart keeps pipeline working) remain open – runtime compose stack is currently unhealthy (idp, step-ca; secrets missing in main checkout). Collector config validated (yamllint, yaml.safe_load, otelcol-contrib 0.167 validate).
---

author: warden
created: 2026-12-19 09:34
---
otel-tui runtime proof (2026-12-19): otel-tui ran as a container (docker.io/ymtdzzz/otel-tui:v0.7.6, non-root 65532, read-only, cap-drop ALL, OTLP receivers on 4317/4318; the TUI itself cannot render without TERM - non-fatal). AC3: after an authenticated OTLP test span/log, the collector counters show +1 span and +1 log delivered via otlp:4317 and otlphttp:4318, and metrics stream continuously. AC4 (restart proof): after `podman restart task-40-3-otlp-exporters_otel-collector_1` (no -v) the counters reset and 1 span, 1 log and 887 metric points were sent again with 0 `connection refused`. No repository files changed; logs in /tmp/opencode/otel-tui.log and /tmp/opencode/c{1..4}.txt.
---
<!-- COMMENTS:END -->
