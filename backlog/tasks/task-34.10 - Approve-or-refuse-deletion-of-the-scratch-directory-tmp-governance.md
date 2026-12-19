---
id: TASK-34.10
title: Approve or refuse deletion of the scratch directory tmp/governance
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 15:15'
updated_date: '2026-12-13 15:46'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34
type: task
ordinal: 104000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The dry run of scripts/clean-tmp.sh in standard mode reported a single deletion candidate: tmp/governance with the file task-34.3-specs.diff (23 KB). The orchestrator never runs the apply mode without the express approval of the human. The open decision is whether the directory may be deleted. Gate evidence logs under tmp/validator and tmp/judge are not candidates and must not be deleted.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The human approves or refuses the deletion of tmp/governance
- [x] #2 If approved the deletion is executed with scripts/clean-tmp.sh apply mode and reported
- [x] #3 Gate evidence logs under tmp/validator and tmp/judge remain untouched
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 15:26
---
Entered by the backlog lane on behalf of the orchestrator. | New dry run of scripts/clean-tmp.sh in standard mode, exit 0, no deletion performed. Candidates now reported: tmp/chronicler (1174 B, 866 minutes old), tmp/governance (23743 B, 1001 minutes old) and tmp/judge (10345 B, 203 minutes old). tmp/validator is not a candidate. Two consequences: first, the candidate list in this task is incomplete and the human decision must cover all three directories; second, tmp/judge holds gate evidence that must never be deleted, so the script proposes a path that the project rule forbids to delete. The deletion of tmp/governance remains unapproved and no apply run was executed.
---

author: orchestrator
created: 2026-12-13 15:37
---
Entered by the backlog lane on behalf of the orchestrator; records the decision of the human of 2026-12-13. | Verbatim answer of the human: T34.10: OK. The human approves the deletion of the scratch directory tmp/governance. The other candidates of the dry run are handled separately: tmp/judge holds gate evidence and must never be deleted, and the protection is tracked in TASK-46. No deletion has been executed yet.
---
<!-- COMMENTS:END -->
