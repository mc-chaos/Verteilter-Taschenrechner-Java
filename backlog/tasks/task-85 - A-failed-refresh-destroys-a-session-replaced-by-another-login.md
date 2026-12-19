---
id: TASK-85
title: A failed refresh destroys a session replaced by another login
status: Done
assignee: []
created_date: '2026-12-15 21:31'
updated_date: '2026-12-16 09:50'
labels:
  - bug
  - m4
  - auth
dependencies: []
type: bug
ordinal: 200000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F8 of TASK-78: in the invalid_grant catch, destroy(httpSession) runs without re-reading the session, so A's failed refresh can invalidate B's fresh session in the same browser session. Fix: loadOrGone + isSameSession in the catch; destroy only if the session is the same, else ACTIVE. Valid: test with blocked refresh replacing stored[0], then invalid_grant; new session must survive.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A failed refresh only destroys the session when it is still the same session (loadOrGone + isSameSession in the invalid_grant catch); otherwise it returns ACTIVE.
- [x] #2 A test proves it: a blocked refresh that replaces the stored session, then invalid_grant, leaves the new session alive.
- [x] #3 Existing BFF session tests stay green.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 09:38
---
Judge-Votum TASK-85: PASS

Geprüft gegen git diff origin/main..HEAD (Commits aa057bd Role prover, a4f3a79 Role smith; 2 Dateien, +46/-2) im Worktree worktrees/M4/task-85-refresh-discard.

AC1 erfüllt: BffSessionService.java:157-164 liest im invalid_grant-Catch current = load(httpSession) neu und gibt ACTIVE zurück, wenn current vorhanden ist und isSameSession(session, current, refreshCredential) falsch ist (Definition 222-226: gleiches Subjekt und gleiches Refresh-Credential). load (75-87) liefert bei invalidierter oder fehlender Session null und entspricht damit der Gone-Semantik; ein separater loadOrGone-Helper existiert im Code nicht (Grep-Treffer nur in BffSessionFilterWebTest.java:30 als Kommentar). Fallanalyse: ersetzt -> ACTIVE; gleiche Session -> destroy/DESTROYED (164); Session fehlt (current == null) -> destroy läuft tolerant über den IllegalStateException-Catch in destroy (283-291) und kann keinen neuen Login treffen, denn ein neuer Login läge als current != null vor.

AC2 erfüllt und nicht vakuum: BffSessionServiceTest.java:360-392 ersetzt im Refresh-Lambda (Zeile 377) die gespeicherte Session durch eine neue (user-2, refresh-new) und wirft dann invalid_grant (378-383); Assertions: Ergebnis ACTIVE, servletSession.isInvalid() ist false, load ist dieselbe Replacement-Instanz (387-391). Vor dem Fix zerstörte der Catch die Session unbedingt (siehe Diff origin/main), passend zum gemeldeten Rot (expected ACTIVE but was DESTROYED). Würde das Lambda nicht laufen, schlüge die isSameAs-Assertion fehl.

AC3 erfüllt, selbst gelaufen: './mvnw -o -pl frontend -Dtest=BffSessionServiceTest test' -> Tests run: 30, Failures: 0, Exit 0; './mvnw -o -pl frontend test' -> Tests run: 170, Failures: 0, Exit 0. Die bestehenden invalid_grant-Tests der gleichen Session (BffSessionServiceTest.java:316, 334, 349) sind darin enthalten und grün, der destroy-Pfad für die gleiche Session bleibt also erhalten.

Keine offenen Auflagen aus früheren Gates (keine Voten/Kommentare vorab im Task), kein TODO im Diff, git diff --check Exit 0. Keine Auflagen.
---

author: orchestrator
created: 2026-12-16 09:50
---
Judge: PASS. Review: PASS (F1/R1/N1/N2 filed as TASK-101). Merged via PR 66, commit 8e99de7.
---
<!-- COMMENTS:END -->
