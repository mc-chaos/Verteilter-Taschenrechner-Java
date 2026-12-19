---
id: TASK-34.7.14
title: 'B1: Client-Secrets pro Workload trennen (Frontend/Backend)'
status: Done
assignee: []
created_date: '2026-12-14 20:50'
updated_date: '2026-12-15 14:16'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: high
type: bug
ordinal: 160000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: Frontend und Backend mounten dieselbe clients.conf; jeder Container sieht das fremde Secret, das Frontend könnte operator:invoke-Token minten. Fix: getrennte Secret-Dateien je Dienst, fail-closed ohne eigenes Secret.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Frontend und Backend mounten getrennte Secret-Dateien
- [x] #2 Jeder Dienst sieht nur sein eigenes Client-Secret
- [x] #3 Fehlendes eigenes Secret führt zu fail-closed
- [x] #4 Frontend kann kein operator:invoke-Token minten
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:56
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 belegt — podman-compose.yml mountet getrennt ./secrets/idp/frontend.conf (Zeile ~78) und ./secrets/idp/backend.conf (Zeile ~149); kein clients.conf-Mount. AC2 NICHT vollständig belegt — backend.conf enthält nur IDP_BACKEND_CLIENT_SECRET, aber frontend.conf enthält IDP_FRONTEND_CLIENT_SECRET UND IDP_CLEANUP_CLIENT_SECRET (Frontend sieht also Cleanup-Secret mit); shared clients.conf existiert noch unter secrets/idp/clients.conf, wird aber nicht gemountet. AC3 belegt (fail-closed): frontend HttpTokenRefreshClient wirft IllegalStateException bei leerem client-secret; TokenExchangeClient/DispatchConfig verlangen Property ohne Default (Startup-Fail); CleanupServiceIdentity.fromEnvironment() wirft bei fehlendem IDP_CLEANUP_CLIENT_SECRET. AC4 belegt — Frontend erhält kein IDP_BACKEND_CLIENT_SECRET (nicht in frontend.conf, backend.conf nicht gemountet); Token-Exchange nutzt Frontend-Credentials. Status bleibt offen wegen AC2.
---

author: governance
created: 2026-12-15 14:16
---
Nachweis: cleanup.conf getrennt gemountet, eigener cleanup-Service, idp-init.sh erzeugt es (Commit 1c4ba45); lokales frontend.conf wird beim nächsten idp-init-Lauf bereinigt.
---
<!-- COMMENTS:END -->
