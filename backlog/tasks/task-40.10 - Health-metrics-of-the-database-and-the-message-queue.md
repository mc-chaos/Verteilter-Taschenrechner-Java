---
id: TASK-40.10
title: Health metrics of the database and the message queue
status: To Do
assignee:
  - warden
created_date: '2026-12-13 11:51'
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
- [ ] #1 Health metrics of H2 and ActiveMQ Artemis are collected from their management endpoints and exported via OTLP
- [ ] #2 The metrics are visible in otel-tui next to the Actuator health metrics
<!-- AC:END -->
