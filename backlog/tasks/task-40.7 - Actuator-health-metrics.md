---
id: TASK-40.7
title: Actuator health metrics
status: Done
assignee:
  - smith
created_date: '2026-12-13 11:50'
updated_date: '2026-12-19 00:35'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: feature
ordinal: 82000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The health of the services must be visible as OTLP metrics next to their Actuator endpoints.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Health metrics of the Actuator endpoints are exported via OTLP for backend / frontend / operator services
- [ ] #2 The status of /actuator/health is visible as a metric (UP / DOWN) in otel-tui
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 00:35
---
Merged via PR #94 (stacked / merged through #91). Status set to Done per the human's direction. Remaining runtime criteria (otel-tui display of health metric UP/DOWN) are tracked in the human acceptance TASK-40.15; AC#1-#2 left unchecked as runtime verification is pending in TASK-40.15.
---
<!-- COMMENTS:END -->
