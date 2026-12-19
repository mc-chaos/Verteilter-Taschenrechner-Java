---
id: TASK-93
title: Wire the webui JS tests into a gate
status: Done
assignee: []
created_date: '2026-12-16 00:05'
updated_date: '2026-12-17 17:27'
labels:
  - testing
  - webui
  - m4
dependencies: []
type: task
ordinal: 208000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1/F2 of TASK-74: tests/unit/webui/result-polling.test.mjs runs only manually (no package.json, no Maven target, no hook). docs/testing.md section 9 requires relevant tests before merge. Add 'node --test tests/unit/webui/*.test.mjs' to the gate test run, and add a precondition assertion in the test (sign-in link hidden before the 401 step) so the assertion is not vacuous.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-17 17:20
---
Judge-Gate TASK-93: CONDITIONAL (= pass mit Auflagen J1-J3)

Teil 1 - Gate-Verdrahtung erfuellt (funktional):
- .githooks/hooks/pre-commit/060-webui-js-tests:1-42 (git mode 100755): bash -n OK, shellcheck OK; Zeile 34-40 sammelt tests/unit/webui/*.test.mjs und fuehrt node --test aus; set -euo pipefail (Z.16) ohne || true, Autohook propagiert Non-zero ( .githooks/autohook.sh:261-270) und scannt das Verzeichnis (autohook.sh:192,214-225).
- Direktlauf Hook HEAD: HOOK_EXIT=0, 2/2 pass. Eigenstaendiger Lauf node --test tests/unit/webui/*.test.mjs: EXIT=0, tests 2/pass 2/fail 0.

Teil 2 - Vorbedingung nicht vakuum, erfuellt:
- tests/unit/webui/result-polling.test.mjs:135-139 und :173-177 asserten sign-in.hidden==true vor dem 401-Schritt (__calculate Z.141/179). Nicht vakuum: sign-in ist nicht in INITIAL_HIDDEN (Z.25, Default hidden=false Z.38); nur showSignedIn in services/webui/app.js:115 setzt true.
- Negativkontrolle (Temp-Kopie /tmp/opencode/t93neg, Repo unveraendert): app.js showSignedIn auf hidden=false mutiert -> node --test EXIT=1, beide Tests failen exakt an der Precondition-Assertion (false !== true). Damit wuerde die Assertion bei fehlender Vorbedingung scheitern.

Ohne node: sinnvoll im Projektmuster, aber kein hartes Gate - Hook Z.28-32 exit 0 mit Hinweis; simuliert (PATH nur mit git/bash-Symlinks): NONODE_EXIT=0, Meldung WebUI JavaScript tests skipped. Kein falsches Pass.

Doku: docs/testing.md:128-131 (Abs.6 inkl. Skip ohne node) und :164-166 (Abs.9), CHANGELOG.md:136-140 korrekt zum Kommando/Hook. Keine TODO im Diff (git diff | grep TODO: leer).

Auflagen (einzeln pruefbar):
J1 Aktivierung in allen Worktrees nach Merge: Aktuell ist 060 per echtem Git-Dispatch inaktiv - gemeinsames .git/hooks/pre-commit -> ../../.githooks/autohook.sh (Haupt-Checkout), Autohook loest script_dir/hooks/% auf (autohook.sh:192); ls Haupt-Checkout .githooks/hooks/pre-commit zeigt nur 010-050, kein 060. Auflage: nach Merge Haupt-Checkout aktualisieren und nachweisen, dass ein pre-commit-Dispatch in einem Worktree BEGIN 060-webui-js-tests ausfuehrt/gruen endet.
J2 docs/quality.md nachziehen: Tabelle in :32-45 listet 060 nicht und behauptet Sole-Exception MegaLinter (:32,:41), obwohl 060 die ganze Suite unabhaengig von Staged-Dateien laeuft. Auflage: 060-Zeile ergaenzen und Sole-Exception-Satz korrigieren (vor Merge, Docs-Lane).
J3 docs/testing.md Abs.9 (:164-166) um Ohne-node-Skip ergaenzen wie Abs.6 (:131), damit mandatory nicht fuer node-lose Umgebungen gilt. Auflage: Satz zur Skip-Praxis in Abs.9 aufnehmen (mit J2 in einem Docs-Fix).

Naechster Schritt: J2+J3 auf Branch fixen, J1 als Merge-/Aktivierungsnachweis; dann Judge-Re-Check der Dokuzeilen.
---

author: orchestrator
created: 2026-12-17 17:27
---
Judge: CONDITIONAL - J2/J3 fixed in 49f06ec, J1 proven by a dispatch commit in a fresh origin/main worktree (main checkout untouched, TASK-82). Review: FAIL was based on stale F1/F2 (fixed at HEAD); F3/F4/R1 filed as follow-up. Test gate: task-relevant checks PASS (node 2/2, shellcheck, hook direct run); bats suite red for pre-existing tempdir causes, unrelated. Merged via PR https://github.com/mc-chaos/Verteilter-Taschenrechner-Java/pull/73, commit 222c35a4a67df9201f84312b0f3fb00a66ff0de3.
---
<!-- COMMENTS:END -->
