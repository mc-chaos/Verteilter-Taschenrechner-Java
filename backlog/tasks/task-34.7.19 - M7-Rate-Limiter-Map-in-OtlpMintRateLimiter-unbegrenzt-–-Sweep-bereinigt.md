---
id: TASK-34.7.19
title: 'M7: Rate-Limiter-Map in OtlpMintRateLimiter unbegrenzt – Sweep bereinigt'
status: Done
assignee: []
created_date: '2026-12-14 20:51'
updated_date: '2026-12-15 13:56'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: low
type: bug
ordinal: 165000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: Rate-Limiter-Map in OtlpMintRateLimiter wächst unbegrenzt – abgelaufene Einträge im Sweep löschen.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Abgelaufene Einträge werden im Sweep aus der Map gelöscht
- [x] #2 Map wächst nicht unbegrenzt bei vielen Client-IDs
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:56
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 belegt — OtlpMintRateLimiter.tryAcquire() sweeped vor Insert über alle Einträge (prune + remove bei leer). AC2 belegt — Test sweepRemovesExpiredSessionKeyFromMap bestätigt Entfernung abgelaufener Keys; concurrentSweepAndMintLoseNoMint bestätigt keine unbegrenzte Altlast/kein Verlust frischer Mints. Alle ACs belegt -> Done.
---
<!-- COMMENTS:END -->
