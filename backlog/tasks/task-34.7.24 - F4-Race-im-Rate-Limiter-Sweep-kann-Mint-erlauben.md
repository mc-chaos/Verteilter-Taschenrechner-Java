---
id: TASK-34.7.24
title: 'F4: Race im Rate-Limiter-Sweep kann Mint erlauben'
status: Done
assignee: []
created_date: '2026-12-14 21:46'
updated_date: '2026-12-14 21:55'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: medium
type: bug
ordinal: 171000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Race im Rate-Limiter-Sweep kann einen Mint erlauben (OtlpMintRateLimiter:47-66).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-14 21:55
---
Limiter-Sweep unter gemeinsamem Lock, Commit d306c0c, Nebenläufigkeitstest 1db38e7
---
<!-- COMMENTS:END -->
