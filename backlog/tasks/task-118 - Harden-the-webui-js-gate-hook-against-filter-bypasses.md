---
id: TASK-118
title: Harden the webui js gate hook against filter bypasses
status: Done
assignee: []
created_date: '2026-12-17 20:26'
updated_date: '2026-12-18 07:47'
labels:
  - m4
dependencies: []
ordinal: 233000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-106 review (PASS, non-blocking F3-F7/R1/R2): F3 git diff --cached --name-only quotes non-ASCII/newline/tab paths, so services/webui/ü.js is skipped -> use -z with mapfile -d ''. F4 --diff-filter=ACMR misses typechange (T) and unmerged (U) entries -> add T and document why D is absent. F5 deleting or renaming all tests/unit/webui/*.test.mjs in the same commit silences the hook -> if webui source is staged but no test files are in the index, exit 1 instead of skip. F6 process substitution swallows git exit codes -> check the git status explicitly and block on error. F7 only top-level *.test.mjs run -> nested test files are silently ignored. R1 missing node skips locally (documented, CI covers it). R2 tests can be weakened in the same commit (inherent, review covers it).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: validator
created: 2026-12-17 21:28
---
Test: PASS (final, HEAD 7c2e5f7). Worktree clean, diff-only files checked: bash -n and shellcheck clean, bats tests/unit/webui-js-gate.bats 8/8 (3x deterministic), full bats suite 24/24.
---

author: paladin
created: 2026-12-17 21:28
---
Review: PASS (paladin, final round, HEAD 7c2e5f7). F1 fixed: two positive controls added (green index with staged source passes; no webui change skips even with a failing test in the index), so the suite is symmetric - always-0 caught by the negative tests, always-1 by the positive controls; the exit-1 negative control is methodically sound but its run is not stored in the repo. F3 fixed: git rev-parse --show-toplevel is now explicitly exit-checked. No regression or new gap from fcc9315/7c2e5f7. F2 (CI runs no node --test) is secured as TASK-123; F4 (docs/quality.md and docs/testing.md describe the old top-level glob) belongs to the doc gate. O1: positive control 1 only discriminates always-1, covered by the negative tests. No blocking findings.
---

author: judge
created: 2026-12-18 07:21
---
Votum judge TASK-118: pass. Geprüfter Stand: Branch M4/task-118 HEAD b051e13, rebased auf M4/task-34-merge; Vergleichsbasis 894ca07. Kriterien F3-F7 + Positiv-Kontrollen alle erfüllt (NUL-sichere Indexliste/mapfile -d; --diff-filter=ACMRTU plus git ls-files -u Unmerged-Guard; F5-Abbruch bei gestagter WebUI-Quelle ohne Testdateien; alle git-Exitcodes explizit geprüft; verschachtelte *.test.mjs aus dem Index). Eigene Läufe: bash -n Exit 0, shellcheck Exit 0, bats 8/8 ok, node --test 3/3 pass; Rot-Nachweis gegen den Hook aus 894ca07 rekonstruiert (6/8 not ok). J1 (Branch-Basis) geschlossen. J2 (Rot-Test-Protokoll nicht gespeichert) nicht blockierend. J3 (docs/quality.md:46 verschachtelte node-Tests) und J4 (CHANGELOG) an das Doku-Gate. Votum nicht von judge selbst eingetragen: backlog/ gehört der Rolle backlog.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
