---
id: TASK-34.7.18
title: 'M4: Abgelaufene BFF-Session muss Anfrage mit 401 abbrechen'
status: Done
assignee: []
created_date: '2026-12-14 20:51'
updated_date: '2026-12-15 13:56'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: medium
type: bug
ordinal: 164000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: Anfrage nach Ablauf der BFF-Session läuft noch authentifiziert – BffSessionFilter/BffSessionService bei DESTROYED nicht 401 abbrechend.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 BffSessionFilter/BffSessionService bricht bei DESTROYED/abgelaufener Session mit 401 ab
- [x] #2 Keine authentifizierte Weiterleitung nach Session-Ablauf
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:56
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 belegt — BffSessionFilter.doFilterInternal() prüft ensureFresh() und setzt bei State.DESTROYED response 401 und return (kein filterChain.doFilter). BffSessionService gibt DESTROYED bei Ablauf/Refresh-Fehler/Bounds. AC2 belegt — Filter bricht vor Weiterleitung ab; BffSessionWebTest.expiredBffSessionIsRejectedWithUnauthorizedAndNotServed erwartet 401, leeren Body und invalidierte Session. Alle ACs belegt -> Done.
---
<!-- COMMENTS:END -->
