---
id: TASK-40.6
title: 'Business metrics: usage per operation and duration percentiles'
status: To Do
assignee:
  - smith
created_date: '2026-12-13 11:50'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: feature
ordinal: 81000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The acceptance requires business metrics: how often each operation is used and how long a calculation takes including percentiles.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A counter per basic operation is exported for every calculation
- [ ] #2 A duration histogram or timer per operation is exported so that p50 / p95 / p99 are derivable
- [ ] #3 The metrics are visible in otel-tui after the four acceptance rounds
<!-- AC:END -->
