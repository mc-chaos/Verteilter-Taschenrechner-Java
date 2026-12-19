---
id: TASK-107
title: Finish the webui sign-out cleanup
status: Done
assignee: []
created_date: '2026-12-17 17:46'
updated_date: '2026-12-18 07:47'
labels:
  - webui
  - m4
dependencies: []
type: task
ordinal: 222000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1/F2/T1 of TASK-94: F1 - showSignedOut does not clear the operand inputs, the operator or the CSRF hidden field, so the previous user's form state reappears after the next sign-in; clear them and cover it with a test. F2 - no epoch guard: a late loadHist/calculate response can refill the result area or the history table after sign-out; add an if (!signedIn) guard or an epoch check and a delayed-response test. T1 - the sign-out test covers only the session-poll path and lacks a sign-in precondition.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 20:34
---
Review: PASS (paladin). Epoch is incremented exactly in showSignedOut, which every sign-out path reaches (poll 401, refresh 401/network, calculate 401/no-CSRF, loadHist 401, logout no-CSRF); no check-then-assign race because JS is single-threaded and every check is followed by assignment without an intervening await; the poll loop and loadHist are guarded twice. Form reset covers all fields visible after sign-in. No XSS regression (new sinks are only innerHTML = '' or textContent). Non-blocking: F1 showSignedIn continues after a sign-out that happened while it awaited loadCsrf (can restart polling/loadHist); F2 loadCsrf ignores the epoch and can restore the old CSRF token after sign-out; F3 tests 2/3 lack an in-flight assertion (historyCalls === 2 / results fetch already started); F4 the successful logout submit does not bump the epoch itself (page navigates away).
---

author: judge
created: 2026-12-18 06:54
---
Judge: FAIL – Code-Stand für F1/F2 ist belegt, aber die Gate-Evidenz ist unvollständig.

Geprüft gegen origin/main..HEAD (Basis 0e12e76, HEAD 7d25118) im Worktree worktrees/M4/task-107.

Bestätigt:
- F1 (Formular-Reset): services/webui/app.js:108-111 leert a, b, operator und csrf-param in showSignedOut; Test 1 in tests/unit/webui/signout-resets-form-and-stale-responses.test.mjs prüft alle vier Felder.
- F2 (Epoch-Guard): app.js:71 setzt epoch, app.js:100 erhöht ihn bei jedem Sign-out; Guards app.js:181,191,198,204,211,220,228 in calculate und app.js:236,244 in loadHist; Tests 2/3 decken späte History- bzw. Result-Antworten ab.
- Eigener Lauf: node --test tests/unit/webui/*.test.mjs → 6 pass, 0 fail, Exit 0.
- Rotlauf (app.js von origin/main + neuer Test, Wegwerfkopie ausserhalb des Worktrees): 3/3 not ok, Exit 1 – die Tests sind nicht vakuum.

Offene Mängel:
- F1 [Prozess]: Kein Test-Votum im Task. Die Kommentarliste enthält nur das paladin-Review; docs/project-start.md:180-181 verlangt bei fehlendem Test-Votum zwingend fail. TASK-121 verweist auf einen Testlauf, sein Votum steht aber nicht in TASK-107.
- F2 [Evidenz]: Kein dokumentierter Rot-Test im Task (docs/testing.md §4, docs/project-start.md §6 Punkt 2). Der Rotlauf existiert nur aus meiner eigenen Reproduktion, nicht als versionierte Evidenz im Task.
- F3 [Doku]: CHANGELOG.md ist nicht aktualisiert. git diff --name-only origin/main..HEAD zeigt nur services/webui/app.js und den Test; CHANGELOG.md enthält nur den TASK-94-Eintrag (CHANGELOG.md:285). Verstoss gegen docs/project-start.md §6 Punkt 5 und AGENTS.md §4.
- F4 [T1]: T1 nur teilweise geschlossen. Alle drei neuen Tests lösen den Sign-out ausschliesslich über den Session-Poll aus (test.mjs:236, 286, 319); die anderen Sign-out-Pfade (calculate 401, loadHist 401, Logout) bleiben ungetestet. Die Sign-in-Vorbedingung (zweiter Teil von T1) ist behoben.

Nicht blockierend: Review-F1/F2/F4 sind als TASK-120 (To Do) erfasst; Review-F3 (In-Flight-Assertion in Tests 2/3) ist in keinem Task erfasst.
---

author: validator
created: 2026-12-18 06:57
---
Test: PASS – Grünlauf (Worktree /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M4/task-107, Branch M4/task-107, HEAD 7d25118, Basis origin/main 0e12e76, Worktree sauber): 'node --test tests/unit/webui/*.test.mjs' = Exit 0, 6 Tests, 6 pass, 0 fail (inkl. 3 neue Tests aus signout-resets-form-and-stale-responses.test.mjs: 'sign-in then sign-out clears the operand inputs, the operator and the CSRF field', 'a late history response after sign-out does not refill the history table', 'a late result response after sign-out does not refill the result area'). Rotlauf-Nachweis (alter app.js von origin/main + neuer Test in Wegwerfkopie /tmp/opencode/task-107-redrun-1718432, danach entfernt): 'node --test tests/unit/webui/signout-resets-form-and-stale-responses.test.mjs' = Exit 1, 3 Tests, 0 pass, 3 fail (alle 3 neuen Tests schlagen erwartungsgemäß fehl). Logs: /tmp/opencode/task-107-green-1797576946-1716096.log, /tmp/opencode/task-107-redrun-1797576979-1719183.log
---

author: judge
created: 2026-12-18 06:58
---
Judge (re-run): PASS – die Mängel F1 (Test-Votum) und F2 (Rot-Test) aus Votum #2 sind geschlossen.

Geprüft: origin/main..HEAD (0e12e76..7d25118), Worktree worktrees/M4/task-107 sauber, HEAD unverändert.

Geschlossen:
- Test-Votum: Kommentar #3 (validator, Test: PASS) liegt im Task; Grünlauf node --test tests/unit/webui/*.test.mjs = 6/6, Exit 0, Rotlauf 3/3, Exit 1. Damit ist docs/project-start.md:180-181 erfüllt.
- Rot-Test: #3 dokumentiert Kommando, Exit-Codes und Ergebnis. Stichprobe der Logs /tmp/opencode/task-107-*.log bestätigt 6/6 grün und die Rotlauf-Assertions (operand A: 2 !== "", History: 1 !== 0, Result: "Result: 5" !== "").
- Formular-Reset (services/webui/app.js:108-111) und Epoch-Guard (app.js:71,100 und Guards in calculate/loadHist) bleiben belegt.

Nicht blockierend:
- N1 [Doku]: CHANGELOG.md hat weiterhin keinen TASK-107-Eintrag (git diff --name-only origin/main..HEAD = app.js + Test; CHANGELOG.md:285 nur TASK-94). Das Doku-Gate muss das vor dem Merge nachholen (docs/project-start.md §6 Punkt 5).
- N2 [T1]: Die verbleibenden Sign-out-Pfade sind als TASK-125 (To Do) erfasst; die Sign-in-Vorbedingung ist behoben.
- N3 [Evidenz]: Die Test-Logs liegen nur unter /tmp/opencode (docs/testing.md §9); das Votum selbst steht versioniert im Task.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
