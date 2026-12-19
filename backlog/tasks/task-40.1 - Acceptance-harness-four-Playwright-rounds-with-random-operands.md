---
id: TASK-40.1
title: 'Acceptance harness: four Playwright rounds with random operands'
status: Done
assignee:
  - prover
created_date: '2026-12-13 11:50'
updated_date: '2026-12-19 02:33'
labels: []
milestone: m-5
dependencies: []
parent_task_id: TASK-40
type: task
ordinal: 76000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Repeatable Playwright harness for the human acceptance: four rounds against the compose stack - one per basic operation - with random whole-number operands and the trace ID of each round recorded. It is the basis for the trace assertions.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The harness runs four rounds against the compose stack: addition / subtraction / multiplication / division
- [x] #2 Each round uses random whole-number operands without zero and checks the displayed result against an independently computed expectation
- [x] #3 Each round reads the trace tag from the initial HTML and stores it with the round result
- [x] #4 A round without a trace tag or with a mismatching result fails the harness
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 02:33
---
Merged via PR #104 (e9aadfa). Harness run against the running stack: 4/4 rounds, selfcheck 18/18; records in tmp/m5-acceptance/rounds.jsonl.
---
<!-- COMMENTS:END -->
