---
id: TASK-33
title: Remove the leftover container spike sources
status: Done
assignee:
  - smith
created_date: '2026-12-12 15:34'
updated_date: '2026-12-12 15:39'
labels: []
dependencies: []
type: chore
ordinal: 33000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The root src/ (SpikeApplication, HealthController) is not part of any Maven module and is not built. Remove it after confirming nothing references it.
<!-- SECTION:DESCRIPTION:END -->
