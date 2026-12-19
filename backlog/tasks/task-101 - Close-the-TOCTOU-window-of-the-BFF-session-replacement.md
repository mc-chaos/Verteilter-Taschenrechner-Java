---
id: TASK-101
title: Close the TOCTOU window of the BFF session replacement
status: Done
assignee: []
created_date: '2026-12-16 09:49'
updated_date: '2026-12-17 19:11'
labels:
  - security
  - auth
  - m4
dependencies: []
type: task
ordinal: 216000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1/R1/N1/N2 of TASK-85: F1 - the invalid_grant catch compares under the lock, but the login store() does not take the same lock and the lock key follows the session id, which changeSessionId rotates; a replacement between load and destroy can still end the fresh login. Fix: make store() use the same lock keyed by the session object identity. R1 - after ACTIVE, a request may continue with an old SecurityContext while the session holds the new login's tokens (pre-existing pattern on the success path too); consider a REPLACED state that answers 401 without destroying the session. N1 - no test for current == null in the catch. N2 - no test for the replacement race.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 18:59
---
Judge-Gate TASK-101: CONDITIONAL (fail-mit-Auflagen)

Geprueft gegen HEAD 610326f (88820c7 prover, 5f3ee5a smith, 610326f governance CHANGELOG; ueber origin/main 41bb582; 4 Dateien +192/-27) im Worktree worktrees/M4/task-101-bff-toctou, git status sauber, git diff --check Exit 0, kein TODO im Diff. TASK-101 definiert keine formalen AC; geprueft gegen die Task-Beschreibung und den Orchestrator-Scope F1+N1+N2 (R1 separat).

F1 erfuellt - Race wirklich geschlossen:
- BffSessionService.java:332-338 lockFor nutzt System.identityHashCode der HttpSession statt der Session-ID; 256-271 SessionIdentity fuer den In-Flight-Marker ebenso identitaetsbasiert. changeSessionId rotiert nur die ID auf demselben Objekt, der Stripe bleibt also stabil.
- store() 73-79 und endSession() 452-469 laufen unter demselben Lock.
- invalid_grant-Catch 165-187: erster Re-Read ohne Lock (blockiert einen parallelen Login nicht), dann zweiter Re-Read und destroy atomar unter dem Lock. Ein store() kann nicht zwischen zweiten Read und destroy rutschen, weil store denselben Stripe braucht; er linearisiert entweder davor (zweiter Read sieht die Ersetzung -> ACTIVE/ABSENT, kein destroy) oder danach auf bereits invalidierter Session (sichtbarer Fehler statt still beendeten frischen Logins).
- Kein Lock ueber den IdP-Call: initialer Block endet 150, Catch-Erstlesung ungelockt; kritische Abschnitte enthalten nur load/setAttribute/invalidate. Kein Deadlock-Pfad ersichtlich (keine HttpSessionListener im Frontend-Code, Grep ohne Treffer); 64 Stripes wie zuvor, Kollisionen kosten nur Contention.

N1 erfuellt und nicht vakuum: BffSessionServiceTest.java:428-458 entfernt das Record im Refresh-Lambda und wirft invalid_grant; Assertionen ABSENT und isInvalid==false. Gegen origin/main wuerde der Catch unbedingt destroyen; der Test unterscheidet also wirklich.

N2 erfuellt, deterministisch und nicht vakuum: BffSessionServiceConcurrencyTest.java:238-310. Latches statt Sleeps: die zweite SessionAttribute-Lesung (Catch-Re-Read) blockiert, waehrend der Login-Thread service.store(replacement) ausfuehrt; Rueckgabe des alten Werts, danach muss der zweite Read unter Lock die Ersetzung sehen. Assertions: nicht invalidiert und load ist dieselbe Replacement-Instanz (306-309). Ohne den zweiten Locked-Read wuerde der Catch die soeben gespeicherte Ersetzung invalidieren - genau das TOCTOU-Fenster zwischen Re-Read und destroy ist gepinnt.

Eigener Testlauf: ./mvnw -o -pl frontend test -Dtest='BffSession*' -> Tests run: 49, Failures: 0, Errors: 0, BUILD SUCCESS (auf 5f3ee5a; 610326f aendert nur CHANGELOG.md, Frontend-Code identisch).

Semantik/Nebenwirkungen: Keine blockierende. Null-Fall wechselt von DESTROYED zu ABSENT-mit-Nichtinvalidieren; BffSessionFilter.java:46-58 mappt beide auf 401, fuer den betroffenen Request aequivalent, frischer Login bleibt erhalten.

R1-Abgrenzung inhaltlich vertretbar: ACTIVE bei Ersetzung ist der vorbestehende Success-Path (203-207) und wird durch diesen Fix nicht verschaerft; ein REPLACED-State (401 ohne destroy) veraendert Filter- und SecurityContext-Semantik und ist zu Recht ein separates Design. ABER die behauptete Sicherung als Folge-Task ist im Backlog nicht nachweisbar: Grep REPLACED in backlog/tasks trifft nur TASK-101 selbst, kein eigener R1-Task in der Liste.

Auflage:
J1 [vor Merge] R1-Folge-Task im Backlog anlegen und seine ID in TASK-101 verlinken; Task muss REPLACED-State (401 ohne destroy, Altkontext auf Success- und invalid_grant-Pfad) als eigene Semantikentscheidung beschreiben. Pruefbar: backlog task view <R1-ID> --plain zeigt diesen Scope.
---

author: orchestrator
created: 2026-12-17 19:00
---
Judge J1: R1 is filed as TASK-109 (REPLACED state for the BFF filter); scope and design notes are in that task.
---

author: orchestrator
created: 2026-12-17 19:11
---
Judge: CONDITIONAL - J1 satisfied (R1 filed as TASK-109 and linked). Review: PASS (F1/F2/R3 noted on TASK-109). Test gate: PASS (49 BffSession tests, concurrency 4x green). Docs: CHANGELOG 610326f. submit-maven failed once on a Maven Central 429 and passed after a rerun. Merged via PR 78, commit 0e12e76af6a1d39acbc8d6872b5a658e7f16dd89.
---
<!-- COMMENTS:END -->
