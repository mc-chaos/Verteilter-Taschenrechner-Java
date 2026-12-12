---
id: TASK-37
title: Update the CI workflow actions to the current majors
status: Done
assignee:
  - warden
created_date: '2026-12-12 17:19'
updated_date: '2026-12-12 18:27'
labels: []
dependencies: []
type: chore
ordinal: 50000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
actions/checkout and actions/setup-java are pinned to v4 (Node 20 deprecated). Update the SHA pins to the current majors (v5+), re-enable the Maven cache in setup-java, and validate the workflow.
<!-- SECTION:DESCRIPTION:END -->
