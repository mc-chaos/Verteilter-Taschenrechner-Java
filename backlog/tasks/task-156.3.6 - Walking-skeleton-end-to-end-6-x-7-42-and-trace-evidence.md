---
id: TASK-156.3.6
title: 'Walking skeleton: end-to-end 6 x 7 = 42 and trace evidence'
status: To Do
assignee: []
created_date: '2026-12-28T15:54:50Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.3.5
references:
  - docs/SPECS.md
  - docs/concept.md
  - docs/architecture.md
  - docs/testing.md
parent_task_id: TASK-156.3
type: feature
ordinal: 281000
workflow_history:
  - at: '2026-12-28T15:54:50Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton proof (TASK-156.3.6): Robot Framework E2E acceptance test against the fresh compose stack computes 6 x 7 and sees 42 in the WebUI; result stored in H2 and delivered via Artemis; observability proof that one trace contains frontend and backend spans with the same correlation ID; versioned evidence under docs/nachweise.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 An E2E Robot test computes 6 x 7 and sees 42 in the WebUI
- [ ] #2 The result is stored in H2 and delivered over Artemis
- [ ] #3 One trace contains frontend and backend spans with the same correlation ID and the evidence is versioned
- [ ] #4 PR is green and merged with main synced 0 0
<!-- AC:END -->
