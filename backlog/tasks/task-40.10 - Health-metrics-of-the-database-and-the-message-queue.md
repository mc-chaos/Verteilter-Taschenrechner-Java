---
id: TASK-40.10
title: Health metrics of the database and the message queue
status: Done
assignee:
  - warden
created_date: '2026-12-13 11:51'
updated_date: '2026-12-19 01:18'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: feature
ordinal: 85000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Health metrics of H2 and Artemis are part of the acceptance and must be exported via OTLP.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Health metrics of H2 and ActiveMQ Artemis are collected from their management endpoints and exported via OTLP
- [ ] #2 The metrics are visible in otel-tui next to the Actuator health metrics
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 01:18
---
Merged via PR #99 (f2d498e). AC1 covered by tests; AC2 (otel-tui display) remains a runtime acceptance check in TASK-40.15.
---
<!-- COMMENTS:END -->
