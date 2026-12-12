---
id: TASK-34.8
title: '[story] M4 acceptance with E2E proof and metrics and retro'
status: To Do
assignee: []
created_date: '2026-12-12 15:38'
labels: []
milestone: m-4
dependencies: []
references:
  - docs/SPECS.md
  - docs/PROJECT.md
parent_task_id: TASK-34
type: task
ordinal: 42000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: the acceptance of M4 against its acceptance criteria.

Content: evidence per acceptance criterion, an E2E run with UI login and API token, the milestone metrics and the retro for M4.

Facts:
- E2E is both: login in the browser and API tests with a token.
- Evidence lives in the task and long proofs under docs/nachweise/.
- Cleanup of worktrees and old branches and milestone closures is explicitly not part of this milestone; another session handles it.
- The human approved the start of M4 although M1 through M3 are formally still active (exception from the milestone order); this stays recorded in the epic.

No assignee: the acceptance spans several roles (test evidence and documentation) and is not assigned to one write area.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every M4 acceptance criterion is checked with evidence linked in the task
- [ ] #2 An E2E run proves browser login and API access with a token
- [ ] #3 Milestone metrics are captured
- [ ] #4 A retro for M4 is recorded
<!-- AC:END -->
