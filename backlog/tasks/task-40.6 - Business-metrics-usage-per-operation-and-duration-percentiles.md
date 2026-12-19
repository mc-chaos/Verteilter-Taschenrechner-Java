---
id: TASK-40.6
title: 'Business metrics: usage per operation and duration percentiles'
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

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 00:35
---
Merged via PR #93. Status set to Done per the human's direction. Remaining runtime criteria (otel-tui display of counter/histogram after acceptance rounds) are tracked in the human acceptance TASK-40.15; AC#1-#3 left unchecked as runtime verification is pending in TASK-40.15.
---
<!-- COMMENTS:END -->
