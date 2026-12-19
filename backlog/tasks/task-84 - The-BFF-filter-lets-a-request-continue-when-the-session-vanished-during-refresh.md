---
id: TASK-84
title: >-
  The BFF filter lets a request continue when the session vanished during
  refresh
status: Done
assignee: []
created_date: '2026-12-15 21:31'
updated_date: '2026-12-16 09:29'
labels:
  - bug
  - m4
  - auth
dependencies: []
type: bug
ordinal: 199000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F7 of TASK-78: BffSessionFilter reacts only to DESTROYED; ensureFresh returns ABSENT when the session was invalidated during the IdP call (loadOrGone). The request continues with the pre-invalidation SecurityContext. Fix: treat ABSENT as 401 in the filter or return DESTROYED. Valid: web test invalidating between filter load and ensureFresh, expect 401, no controller call.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 When the session vanished during ensureFresh (ABSENT), the filter answers 401 and the controller is not called.
- [x] #2 A web test proves it: the session is invalidated between the filter load and ensureFresh, the response is 401 and no controller call is recorded.
- [x] #3 Existing BFF session tests stay green.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 09:13
---
Judge-Gate TASK-84: PASS

Geprüft gegen echten Stand (Worktree M4/task-84-bff-vanish, HEAD f52a527, Diff zu origin/main: nur BffSessionFilter.java + neuer Web-Test; Trailer Role: prover/smith, Task: TASK-84; keine neuen TODOs). Keine offenen Auflagen aus Vor-Gates sichtbar.

AC #1 (ABSENT -> 401, Controller nicht aufgerufen): erfüllt.
- BffSessionFilter.java:40-50: nur wenn load() != null, wird ensureFresh ausgewertet; bei DESTROYED oder ABSENT setzt der Filter 401 und kehrt zurück, filterChain.doFilter (:53) wird nicht erreicht.
- ABSENT entsteht im Service nach dem IdP-Aufruf beim Re-Read (BffSessionService.java:168-171) bzw. wenn load im Lock leer ist (:115-118) - beide Pfade jetzt abgedeckt.
- REFRESHED/ACTIVE fallen unverändert in die Chain (:53) durch; DESTROYED-Verhalten unverändert als 401 erhalten. Kein neuer Pfad wird fälschlich blockiert.

AC #2 (Web-Test, nicht vakuum): erfüllt.
- BffSessionFilterWebTest.java:78-79 simuliert exakt die Grenze: load() liefert die Session noch, ensureFresh() antwortet ABSENT (Session zwischen Filter-Load und ensureFresh verschwunden).
- :81-84 verlangt 401 und leeren Body; :86 verify(sessionController, never()).session(...) auf dem per @MockitoBean (:51-52) ersetzten echten Controller-Bean - ein Durchlaufen bis zum Controller würde aufgezeichnet und der leere 200-Mock-Antwortstatus stünde gegen die 401-Erwartung. Rot vor dem Fix ist belegt (expected:<401> but was:<200>, Exit 1): genau das Durchlaufen durch die Chain.
- Echte Filterkette: Test :60-62 DelegatingFilterProxy, Registrierung SecurityConfig.java:93-94 addFilterAfter SecurityContextHolderFilter. Kein isolierter Unit-Mock ohne Filterkette.

AC #3 (bestehende BFF-Session-Tests grün): erfüllt, selbst gelaufen (sequenziell im Worktree).
- ./mvnw -o -pl frontend -Dtest=BffSessionFilterWebTest test -> Tests run: 1, Failures: 0, BUILD SUCCESS, Exit 0.
- ./mvnw -o -pl frontend test -> Tests run: 169, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS, Exit 0 (enthält u. a. BffSessionWebTest expired/invalidated, BffSessionServiceTest inkl. REFRESHED-Pfade, Concurrency-Test).

Dokumentation: keinenutzer sichtbare Verhaltensänderung über den Bugfix hinaus; CHANGELOG/README ist Aufgabe des nachfolgenden Documentation-Gates (chronicler), nicht dieses Votums.

Ergebnis: PASS, keine Auflagen.
---

author: orchestrator
created: 2026-12-16 09:29
---
Judge: PASS. Review: PASS (F1-F4 filed as TASK-100). Merged via PR 65, commit f922d9c.
---
<!-- COMMENTS:END -->
