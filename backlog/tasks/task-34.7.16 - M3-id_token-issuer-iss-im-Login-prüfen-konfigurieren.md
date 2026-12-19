---
id: TASK-34.7.16
title: 'M3: id_token issuer (iss) im Login prüfen/konfigurieren'
status: Done
assignee: []
created_date: '2026-12-14 20:50'
updated_date: '2026-12-15 13:56'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: medium
type: bug
ordinal: 162000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: id_token-iss im Login nicht konfiguriert geprüft – frontend/application.yml ohne issuer-uri.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 frontend/application.yml enthält issuer-uri (oder gleichwertige iss-Prüfung)
- [x] #2 Login lehnt id_token mit falscher/fehlender iss ab (fail-closed)
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:56
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 belegt — frontend/src/main/resources/application.yml enthält issuer-uri für resourceserver.jwt (Zeile ~59) und calculator.idp.issuer-uri (Zeile ~91) mit Kommentar zur expliziten iss-Prüfung. AC2 belegt — SecurityConfig.requireIdTokenIssuer() lehnt null/fehlende oder abweichende iss fail-closed ab (OAuth2AuthenticationException); OidcLoginIssuerTest.idTokenWithAnotherIssuerIsRejected belegt Ablehnung bei falscher iss und keine BFF-Session. Code prüft auch fehlende iss (null-Guard). Alle ACs belegt -> Done.
---
<!-- COMMENTS:END -->
