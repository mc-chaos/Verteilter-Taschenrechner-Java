---
id: TASK-34.9
title: Decide on the two Kanidm spike tasks TASK-34.1.1.1 and TASK-34.1.1.2
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 15:15'
updated_date: '2026-12-15 06:16'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34
type: task
ordinal: 103000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Two spike tasks from story 34.1 are still on To Do, although the decision for the identity provider was taken in ADR-010 in favour of Rauthy and the Kanidm spike was abandoned. The open question for the human is whether both spike tasks shall be closed with a comment recording that ADR-010 superseded them, and which status value expresses that, or whether they stay open. The orchestrator recommends closing both with a comment and the status that the project uses for superseded work; the status vocabulary is to be confirmed by the human.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The human decides whether the two spike tasks are closed or stay open
- [ ] #2 If they are closed the closing comment names ADR-010 as the superseding decision
- [ ] #3 The status value used for a superseded task is confirmed by the human
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 15:38
---
Entered by the backlog lane on behalf of the orchestrator; records the decision of the human of 2026-12-13. | Verbatim answer of the human: T34.9: OK, wir haben uns gegen Kanidm entschieden. The human decides that both Kanidm spike tasks TASK-34.1.1.1 and TASK-34.1.1.2 are closed, because ADR-010 decided in favour of Rauthy. The closing comments name ADR-010 as the superseding decision. The status value for superseded work is to be taken from the project task management rules; the human did not name a value.
---

author: orchestrator
created: 2026-12-15 06:16
---
Decision (human, 2026-12-15): no Kanidm - the M4 identity provider is Rauthy. The two Kanidm spikes are obsolete.
---
<!-- COMMENTS:END -->
