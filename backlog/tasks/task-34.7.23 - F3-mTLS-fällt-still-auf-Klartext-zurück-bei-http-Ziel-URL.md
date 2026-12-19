---
id: TASK-34.7.23
title: 'F3: mTLS fällt still auf Klartext zurück bei http-Ziel-URL'
status: Done
assignee: []
created_date: '2026-12-14 21:46'
updated_date: '2026-12-14 21:55'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: medium
type: bug
ordinal: 170000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Wenn Bundle gesetzt, aber Ziel-URL http ist, fällt mTLS still auf Klartext zurück (BearerTokenMessageSender:40, RemoteCalculator:66-70). Start soll stattdessen fehlschlagen.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-14 21:55
---
fail-fast bei http-Ziel-URL, Commit d306c0c, Test 1db38e7
---
<!-- COMMENTS:END -->
