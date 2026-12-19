---
id: TASK-34.4.10
title: '[decision] Add ADR-013 addendum for concrete session store'
status: Done
assignee: []
created_date: '2026-12-14 11:44'
updated_date: '2026-12-14 21:25'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.4
type: task
ordinal: 146000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Add a dated addendum to ADR-013 (status stays accepted). Record the concrete server-side session store as an in-memory BFF store in the single frontend process where a restart ends sessions as decided in the design. Do not make a new decision.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 ADR-013 contains a dated addendum that records the in-memory BFF session store in the single frontend process
- [x] #2 The addendum states that a frontend restart ends sessions
- [x] #3 ADR-013 keeps status accepted and the addendum names the design as source
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
created: 2026-12-14 21:24
---
2026-12-14: Nachtrag in docs/adr/ADR-013-session-storage.md (Worktree worktrees/M4/task-34-authentication, Abschnitt 'Nachtrag: Concrete session store', Status bleibt accepted) ergaenzt: BFF-In-Memory-Session-Store (Spring Session, kein Redis), eine Frontend-Instanz, HttpOnly/Secure/SameSite=Lax-Cookie nur mit opaker Referenz, Access-Token nur im Speicher, Neustart beendet Sessions, Ablauf -> 401, Rollenwechsel beim Refresh -> Session verworfen. Status nicht veraendert - Done setzt der Orchestrator nach Pruefung.
---
<!-- COMMENTS:END -->
