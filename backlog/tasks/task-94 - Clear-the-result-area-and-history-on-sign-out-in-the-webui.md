---
id: TASK-94
title: Clear the result area and history on sign-out in the webui
status: Done
assignee: []
created_date: '2026-12-16 00:05'
updated_date: '2026-12-17 17:45'
labels:
  - webui
  - m4
dependencies: []
type: task
ordinal: 209000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F3 of TASK-74: showSignedOut (services/webui/app.js:91-100) clears sessionUser but not result-area or the history table, so the previous user's last result stays visible after a new sign-in in the same browser. Optional hardening: clear both in showSignedOut.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 17:38
---
Judge-Gate TASK-94: PASS

Geprueft gegen HEAD 670288a (Fix 9e9f8a7, Test 670288a ueber origin/main 222c35a):

1. Fix vollstaendig: services/webui/app.js:102-105 leert in showSignedOut die result-area (textContent = "") und den #history-table tbody (innerHTML = ""), jeweils mit Guard. Bestehende Sign-out-Semantik in app.js:91-99 unveraendert (Polling stoppen, Tokens zuruecksetzen, signIn sichtbar, logoutForm/sessionUser/appMain versteckt, sessionUser geleert); Diff nur +6 Zeilen in app.js.

2. Test nicht vakuum: tests/unit/webui/signout-clears-state.test.mjs:181ff. baut die Vorbedingung auf (app-main sichtbar, History mit 1 Zeile, Ergebnis "Result: 5"), loest den Sign-out per 401-Session-Poll aus und assertiert danach sign-in sichtbar / app-main hidden sowie result-area = "" und 0 History-Zeilen. Eigener Lauf gegen HEAD: node --test tests/unit/webui/*.test.mjs = 3 pass, 0 fail, Exit 0 (inkl. der beiden bestehenden 401-Tests).

3. Rot-Nachweis / TDD: Eigene Reproduktion in einer Wegwerfkopie ausserhalb des Worktrees (app.js von origin/main + neuer Test) ergibt Exit 1 mit "Result: 5 !== ''" an signout-clears-state.test.mjs:207 - exakt der behauptete Rotlauf vor dem Fix. Kein roter Commit als Nachweis noetig: .githooks/hooks/pre-commit/060-webui-js-tests fuehrt alle WebUI-Tests aus und blockiert bei fehlschlagendem Test jeden Commit; der Rotnachweis ist als reproduzierbarer Lauf belegt, nicht nur behauptet. Damit fuer den TDD-Nachweis akzeptabel.

Auflagen: keine. Keine TODOs ohne Task in den geaenderten Dateien.
---

author: orchestrator
created: 2026-12-17 17:45
---
Judge: PASS. Review: PASS (F1/F2 filed). Test gate: PASS (3/3 webui, hook 060 green, nginx sample green). Docs: CHANGELOG entry 77abf8e. Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/74, commit 63cdef2047b34136919445539510ce185d67b889.
---
<!-- COMMENTS:END -->
