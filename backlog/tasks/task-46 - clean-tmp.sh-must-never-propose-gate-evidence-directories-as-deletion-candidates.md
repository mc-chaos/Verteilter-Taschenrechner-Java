---
id: TASK-46
title: >-
  clean-tmp.sh must never propose gate evidence directories as deletion
  candidates
status: Done
assignee:
  - warden
created_date: '2026-12-13 15:26'
updated_date: '2026-12-15 20:08'
labels: []
milestone: m-4
dependencies: []
type: bug
ordinal: 105000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The dry run of scripts/clean-tmp.sh proposes tmp/judge as a deletion candidate, although gate evidence logs under tmp/judge and tmp/validator must never be deleted. The script currently skips only symbolic links and git-tracked paths. The task is to protect the gate evidence directories from the candidate list without weakening the behaviour for ordinary scratch directories, and to prove it with a dry run that lists them as protected. The apply mode is not part of this task and stays subject to the express approval of the human.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A dry run does not list tmp/judge or tmp/validator as deletion candidates.
- [ ] #2 Ordinary scratch directories are still listed as candidates.
- [ ] #3 The protection is documented in the script and in the documentation of the script.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-15 20:08
---
Merged via PR 49 (46a0deb); status corrected.
---
<!-- COMMENTS:END -->
