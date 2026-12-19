---
id: TASK-34.7.31
title: 'F11: Refresh übernimmt neues id_token ohne Issuer-Prüfung'
status: Done
assignee: []
created_date: '2026-12-14 21:46'
updated_date: '2026-12-14 21:55'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: low
type: bug
ordinal: 178000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Refresh übernimmt neues id_token ohne Issuer-Prüfung (BffSessionService:94-100 vs. SecurityConfig:150-160).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-14 21:55
---
id_token-Issuer-Prüfung im Refresh, Commit d306c0c, Tests 1db38e7
---
<!-- COMMENTS:END -->
