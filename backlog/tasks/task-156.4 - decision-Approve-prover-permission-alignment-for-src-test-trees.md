---
id: TASK-156.4
title: '[decision] Approve prover permission alignment for src/test trees'
status: To Do
assignee:
  - Mensch
created_date: '2026-12-28T15:48:54Z'
labels: []
milestone: m-7
dependencies: []
parent_task_id: TASK-156
type: task
ordinal: 275000
workflow_history:
  - at: '2026-12-28T15:48:55Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
During TASK-156.2 the prover could not edit tests under backend/src/test and frontend/src/test via the edit/write tools: opencode.jsonc grants prover edit on **/src/tests/** and **/worktrees/**/src/tests/** (typo) instead of **/src/test/**, and write only on tests/** and worktrees/**/tests/**. The role table and hook grant prover **/src/test/**. In TASK-156.2 smith applied the mechanical loopback fix in the test files; no permission file was changed. Proposed human approval: align the prover edit/write resource patterns in opencode.jsonc to cover **/src/test/** and worktrees/**/src/test/** while keeping tests/**, matching the role table; this is a host permission change and takes effect only after confirmed host reload. No change until approved.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Human decision on the prover src/test permission alignment is recorded
- [ ] #2 If approved the opencode.jsonc patterns and docs/agents.md are updated with role table alignment and reload gate documented
<!-- AC:END -->
