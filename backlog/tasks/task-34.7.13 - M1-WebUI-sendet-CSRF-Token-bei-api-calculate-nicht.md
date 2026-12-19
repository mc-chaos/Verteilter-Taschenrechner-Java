---
id: TASK-34.7.13
title: 'M1: WebUI sendet CSRF-Token bei /api/calculate nicht'
status: Done
assignee: []
created_date: '2026-12-14 20:50'
updated_date: '2026-12-15 14:16'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: high
type: bug
ordinal: 159000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: WebUI sendet beim Rechnen kein CSRF-Token – services/webui/app.js POST /api/calculate ohne Header → 403; Test für die UI-Aktion fehlt.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 WebUI POST /api/calculate sendet CSRF-Token im Header
- [x] #2 Test für die UI-Rechenaktion vorhanden
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:55
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 belegt — services/webui/app.js lädt CSRF via GET /api/csrf (loadCsrf) und sendet bei POST /api/calculate Header [c.headerName]: c.token (Zeilen ~163-172). AC2 NICHT vollständig belegt — kein Test der UI-Button-Aktion vorhanden; tests/e2e/m4/transport_e2e.robot führt Calculate per Browser-JS-fetch mit CSRF aus (kein Klick auf #calculate), keine JS-Unit-Tests für app.js. Status bleibt offen.
---

author: governance
created: 2026-12-15 14:16
---
Nachweis: Robot-Test klickt #calculate, prüft CSRF-Header, 202, Result 42 und Verlaufszeile; Gegenprobe ohne Header 403 (tests/e2e/m4/login_session.robot, Commit fbaa4d8).
---
<!-- COMMENTS:END -->
