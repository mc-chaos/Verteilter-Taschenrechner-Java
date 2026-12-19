---
id: TASK-34.7.15
title: 'M2: Negativtests für Operator-Authentifizierung'
status: Done
assignee: []
created_date: '2026-12-14 20:50'
updated_date: '2026-12-15 14:16'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: high
type: bug
ordinal: 161000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: Operator-Authentifizierung ohne Negativtests – OperatorJwtValidators/OperatorSecurityConfig ungetestet (401, falsche aud, fehlender Scope, falsches azp, id_token als Bearer).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Tests für 401 bei fehlendem/ungültigem Token
- [x] #2 Tests für falsche aud
- [x] #3 Tests für fehlenden Scope
- [x] #4 Tests für falsches azp
- [x] #5 Test: id_token als Bearer wird abgelehnt
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:56
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): OperatorSecurityTest vorhanden (backend/operator-service/src/test/java/.../OperatorSecurityTest.java). AC1 TEILWEISE — Test requestWithoutTokenIsRejected() belegt 401 bei fehlendem Token; kein expliziter Testfall für 'ungültiges/malformed Token' namentlich vorhanden (Validator-Pfad würde ablehnen, aber kein eigener Test). AC2 belegt: tokenWithoutOperatorAudienceIsRejected(). AC3 belegt: tokenWithoutInvokeScopeIsRejected(). AC4 belegt: tokenOfAnotherAuthorizedPartyIsRejected(). AC5 belegt: idTokenIsRejectedAsBearer() (typ JWT statt at+jwt). Status bleibt offen wegen AC1-Teilabdeckung.
---

author: governance
created: 2026-12-15 14:16
---
Nachweis: Test malformedBearerTokenIsRejected (Commit 22ada5e, Operator-Service 17 Tests grün).
---
<!-- COMMENTS:END -->
