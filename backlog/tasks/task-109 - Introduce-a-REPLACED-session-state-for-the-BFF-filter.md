---
id: TASK-109
title: Introduce a REPLACED session state for the BFF filter
status: Done
assignee: []
created_date: '2026-12-17 19:00'
updated_date: '2026-12-18 07:47'
labels:
  - security
  - auth
  - m4
dependencies: []
type: task
ordinal: 224000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review R1 of TASK-101 (originally R1 of TASK-85): after a detected replacement, ensureFresh returns ACTIVE, so the old request continues with its old SecurityContext while the session record holds the new login's tokens (confused-deputy pattern, also pre-existing on the success path). Consider a new State.REPLACED that answers 401 without destroying the session: DESTROYED = we invalidated it, REPLACED = another login took over, ABSENT = no record. The filter's exhaustive switch forces handling. Design the state transitions first (only on positively detected replacement via !isSameSession, never on transient errors or current == null), then tests, then the implementation.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-17 19:11
---
From the TASK-101 review (PASS): F1 - ABSENT can leave a live session with a SecurityContext; clear it or invalidate, plus a follow-up-request test. F2 - store() can throw IllegalStateException if the session is destroyed while the login waits for the lock; catch and store into a new session. R2 - after a replacement ensureFresh returns ACTIVE while SecurityContextUserTokenProvider reads the new login's token at runtime (confused deputy); priority for the REPLACED design. R3 - document the assumption that one request sees the same HttpSession object instance.
---

author: paladin
created: 2026-12-17 21:07
---
Review: PASS (paladin). REPLACED is returned only after a positive replacement detection (!isSameSession) at the three return sites (invalid_grant fast re-read, invalid_grant under lock, successful refresh); ABSENT and DESTROYED keep their own paths. The filter switch is exhaustive, REPLACED yields 401 without invalidating the new session and without leaking info. The four old tests were tightened (ACTIVE to REPLACED), not weakened. Decision under the same lock as store(), so no TOCTOU. Test gate: targeted tests green, full suite 181/181, replaced tests deterministic 3x. LOW risks: R1 isSameSession is a heuristic (same refresh token value from the IdP could misclassify; a session generation UUID would be the root-cause fix), R2 transient errors return ACTIVE without a re-read, R3/R4 pre-existing TASK-101 items, R5 lock identity assumption. N1: CHANGELOG entry for TASK-109 is missing (doc gate will handle it).
---

author: judge
created: 2026-12-18 06:58
---
Judge: PASS – Geprüft gegen origin/main..HEAD (0e12e76..4b2863f, 4 Dateien +160/-12; Worktree clean). Der Task definiert keine formalen Abnahmekriterien; bewertet gegen Beschreibung und Review-Scope "REPLACED".

Selbst reproduziert: mvn -o test im Worktree frontend → Tests run: 181, Failures: 0, Errors: 0, BUILD SUCCESS; BffSessionServiceTest (35) und BffSessionFilterWebTest (4) dreimal hintereinander grün; git diff --check Exit 0; kein TODO/FIXME im Diff.

Belegt:
- BffSessionService.java:38 neuer State REPLACED. Rückgabe nur nach positiver Ersetzungserkennung (!isSameSession): invalid_grant-Fast-Re-Read 174-175, unter Lock 182-183, Erfolgspfad 204-208. current == null → ABSENT (167-172, 179-181, 201-202); transienter IdP-Fehler → ACTIVE (190-193). Kein Pfad liefert REPLACED bei bloßem Fehler oder fehlendem Record.
- BffSessionFilter.java:46-49 exhaustiver Switch (compilererzwingend), REPLACED → false → 401 (58-59); kein invalidate(), der neue Login bleibt erhalten.
- Tests: BffSessionFilterWebTest.java:157-190 (Replacement während Refresh → 401, leere Antwort, Controller nie aufgerufen, Session nicht invalidiert); BffSessionServiceTest.java:460-570 drei neue Fälle (invalid_grant, erfolgreicher Refresh, gleicher Nutzer erneut eingeloggt); vier bestehende Assertions ACTIVE→REPLACED (166, 196, 226, 421) verschärft statt abgeschwächt.
- Review-Votum paladin: PASS ohne Auflagen. Die Judge-Auflage J1 aus TASK-101 (R1-Folge-Task anlegen) ist mit TASK-109 geschlossen.

Offene, nicht blockierende Punkte (aus TASK-101 übernommen, außerhalb des hier beschriebenen REPLACED-Scopes, keine Gate-Auflage):
F1 – ABSENT hinterlässt ggf. einen live SecurityContext; in diesem Diff nicht adressiert (kein Clear/Invalidate in BffSessionFilter.java:32-40) und kein Folge-Task im Backlog nachweisbar.
F2 – store() fängt IllegalStateException nicht, wenn die Session während des Wartens auf den Lock invalidiert wird (BffSessionService.java:74-80).
R3 – Die Annahme "ein Request sieht dieselbe HttpSession-Instanz" ist über die Lock-Kommentare (45-49, 334-338) hinaus nicht dokumentiert.
N1 – CHANGELOG-Eintrag für TASK-109 fehlt (grep TASK-109/REPLACED in CHANGELOG.md ohne Treffer); laut Review dem Doc-Gate zugeordnet.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
