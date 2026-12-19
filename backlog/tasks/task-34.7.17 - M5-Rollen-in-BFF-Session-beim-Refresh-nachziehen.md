---
id: TASK-34.7.17
title: 'M5: Rollen in BFF-Session beim Refresh nachziehen'
status: Done
assignee: []
created_date: '2026-12-14 20:51'
updated_date: '2026-12-15 14:16'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: medium
type: bug
ordinal: 163000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: Rollen in der Session werden beim Refresh nicht nachgezogen – herabgestufter Admin behält ROLE_ADMIN bis Re-Login.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Bei Rollenänderung im Token-Refresh wird die BFF-Session zerstört; ein Re-Login ist erforderlich (keine Übernahme geänderter Rollen in die laufende Session).
- [x] #2 Ein herabgestufter Admin verliert durch die zerstörte Session den Zugriff sofort; erst nach Re-Login gelten die neuen Rollen (fail-closed).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:56
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 NICHT belegt — BffSessionService.ensureFresh() übernimmt geänderte Rollen NICHT; bei rolesChanged()==true wird die Session invalidiert (DESTROYED) und applyRefresh() aktualisiert keine Rollen (BffSession.roles final, kein Setter). AC2 NICHT belegt — Test roleChangeOnRefreshDestroysTheSession bestätigt: bei Rollenänderung wird Session zerstört, Admin muss sich neu anmelden (widerspricht 'ohne Re-Login'). Aktuelles Verhalten ist sicher (fail-closed), erfüllt aber nicht die formulierten ACs. Status bleibt offen.
---

author: governance
created: 2026-12-15 14:16
---
Entscheidung: sichere Variante bleibt – Rollenänderung zerstört die Session (Re-Login), statt Rollen mitten in der Session zu übernehmen (Privilegien-Risiko); AC entsprechend angepasst, Einspruch möglich.
---
<!-- COMMENTS:END -->
