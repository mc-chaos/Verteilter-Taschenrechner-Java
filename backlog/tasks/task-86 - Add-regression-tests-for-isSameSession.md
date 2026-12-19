---
id: TASK-86
title: Add regression tests for isSameSession
status: Done
assignee: []
created_date: '2026-12-15 21:31'
updated_date: '2026-12-16 10:12'
labels:
  - m4
  - auth
  - testing
dependencies: []
type: task
ordinal: 201000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F9 of TASK-78: the blocker fix is untested - no test for the discard path or 'new session untouched'. Add a test with a successful IdP response while stored[0] is replaced, plus the mutant 'isSameSession always true' must go red.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A test covers a successful IdP response while the stored session was replaced: the refresh result is discarded and the new session stays untouched.
- [x] #2 The mutant 'isSameSession always true' makes this test red (mutation proven).
- [x] #3 BffSessionServiceTest stays green.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 10:04
---
Judge-Gate TASK-86: PASS

AC#1 erfüllt: BffSessionServiceTest.java:204-235 (successfulRefreshOfAReplacedSessionIsDiscardedAndLeavesTheNewLoginUntouched). Im Refresh-Lambda (218-223) wird die gespeicherte Session erfolgreich durch das Replacement ersetzt (212-214: user-2, access-new/refresh-new, Zeitstempel now) und eine erfolgreiche TokenResponse mit refresh-2 zurückgegeben. Geprüft: State ACTIVE (226), Session nicht invalidiert (227-229), Objektidentität via isSameAs auf das Replacement (230), Tokens access-new/refresh-new unverändert (231-232), Zeitstempel refreshTokenIssuedAt/lastAccessAt = now (233-234).

AC#2 erfüllt: Eigene Mutationsprobe in Wegwerf-Kopie unter /tmp/opencode/task-86-judge-probe2, isSameSession auf return true geändert (BffSessionService.java:224). Lauf: Exit 1, Tests run: 31, Failures: 4, u. a. neuer Test Zeile 226: expected: ACTIVE but was: REFRESHED. Kopie danach entfernt.

AC#3 erfüllt: Eigener Grünlauf im Worktree M4/task-86-is-same-session (Commit 55c0116): ./mvnw -pl frontend -am -Dtest=io.github.mcchaos.distributedcalculator.frontend.session.BffSessionServiceTest -Dsurefire.failIfNoSpecifiedTests=false test, Exit 0, Tests run: 31, Failures: 0, Errors: 0.

Nicht vakuum: Der Mutantenlauf beweist, dass State- und Token-Prüfungen den Discard-Pfad tatsächlich erzwingen; Identität (230) und Nicht-Invalidierung (227-229) sind eigenständig geprüft. Hinweis ohne Auflage: Die Zeitstempel des Replacements (now, Zeile 214) fallen mit der fixen Clock (now) zusammen, sodass die Mutantentötung primär über State (226) und Tokens (231-232) trägt.

Diff gegen origin/main: nur BffSessionServiceTest.java (+34 Zeilen), keine TODOs im Diff, Worktree sauber. Keine offenen Auflagen aus früheren Gates.
---

author: orchestrator
created: 2026-12-16 10:12
---
Judge: PASS. Review: PASS (F1-F3 filed as TASK-102). Merged via PR 67, commit dd659f0.
---
<!-- COMMENTS:END -->
