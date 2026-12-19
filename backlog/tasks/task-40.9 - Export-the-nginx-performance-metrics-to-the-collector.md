---
id: TASK-40.9
title: Export the nginx performance metrics to the collector
status: Done
assignee:
  - warden
created_date: '2026-12-13 11:51'
updated_date: '2026-12-19 01:20'
labels: []
milestone: m-5
dependencies:
  - TASK-40.8
parent_task_id: TASK-40
type: feature
ordinal: 84000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The nginx counters must reach the collector and be visible as OTLP metrics.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The nginx counters are scraped and exported as OTLP metrics
- [ ] #2 Request rate / active connections / error counters are visible in otel-tui
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 01:20
---
Merged via PR #100 (568017f). AC1 covered by tests; AC2 (otel-tui display) remains a runtime acceptance check in TASK-40.15.
---
<!-- COMMENTS:END -->
