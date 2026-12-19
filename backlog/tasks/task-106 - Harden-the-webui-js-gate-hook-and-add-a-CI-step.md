---
id: TASK-106
title: Harden the webui js gate hook and add a CI step
status: Done
assignee: []
created_date: '2026-12-17 17:28'
updated_date: '2026-12-18 07:47'
labels:
  - testing
  - webui
  - m4
dependencies: []
type: task
ordinal: 221000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F3/F4/R1 of TASK-93: F3 - the hook tests the working tree, not the index, and runs on every commit even without staged webui changes; run it only when services/webui/** or tests/unit/webui/** is staged and test the index state. F4 - no node version check (clear hint for node < 18). R1 - the gate exists only locally (pre-commit), no CI step; add node --test tests/unit/webui/*.test.mjs to ci.yml with a role that may write .github/.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 20:26
---
Review: PASS (paladin). Index-based testing (git checkout-index), path filter, quoted expansions and Node<18 rejection are correct; cleanup via trap/mktemp is sound. Non-blocking: F1 bash guard requires only 4.0 but mapfile -d needs 4.4 (and docs/quality.md claims 4.0); F2 no pinned actions/setup-node in CI; F3 relevance filter not NUL-safe (non-ASCII paths quoted -> skipped); F4 --diff-filter=ACMR misses typechange; F5 deleting all webui test files in the same commit silences the hook; F6 process substitution swallows git exit codes (fail-open); F7 only top-level test files run. R1 missing node skips locally (documented); R2 tests can be weakened in the same commit (inherent, review covers it). F1/F2 are fixed in the running task; F3-F7 go to a follow-up.
---

author: judge
created: 2026-12-18 06:53
---
Judge: PASS – bewertet wurde der Diff origin/main (0e12e76)..HEAD (5a4a803) im Worktree M4/task-106. Der Task hat keine Abnahmekriterien/DoD; geprüft wurde die Beschreibung.
- F3: Pfadfilter auf services/webui/** und tests/unit/webui/** sowie Test des Index-Stands sind umgesetzt (.githooks/hooks/pre-commit/060-webui-js-tests:41-52 Filter, :78-88 checkout-index-Snapshot). Selbst ausgeführt: Hook ohne gestagte Änderungen -> Exit 0 mit Skip-Meldung.
- F4: Node-Versionsprüfung mit klarer Meldung für Node < 18 (:60-72).
- R1: CI-Schritt in .github/workflows/ci.yml:33-42; warden darf .github/ schreiben (docs/workflow.md:250).
- Review-Auflagen: F1 (Bash-4.4-Guard, :19-27) und F2 (actions/setup-node per SHA gepinnt, ci.yml:35) sind geschlossen; F3-F7 sind als TASK-118 (In Progress) übergeben, R1/R2 dokumentiert.
- Nachweise: bash -n OK, shellcheck Exit 0, node --test tests/unit/webui/*.test.mjs -> 3/3 pass.
Nicht blockierende Findings:
J1: M4/task-118 (7c2e5f7) enthält 5a4a803 nicht; git log --oneline M4/task-118 zeigt als Basis 0e12e76. Die Annahme "TASK-118 baut auf diesem Branch auf" trifft aktuell nicht zu – vor dem Merge ist ein Rebase nötig, da beide Branches dieselbe Hook-Datei ändern.
J2: Doku nicht aktualisiert: docs/quality.md:47-52 nennt 060-webui-js-tests nicht bei der Bash-4.4-Anforderung, docs/testing.md beschreibt das alte Verhalten. Als TASK-119 geparkt.
J3: Pfadfilter ist nicht NUL-sicher (mapfile -t auf git diff --cached --name-only) – bereits an TASK-118 übergeben.
J4: Kein Validator-Testvotum im Task; den vollständigen Staged-Index-Pfad konnte ich mangels Schreibrechten außerhalb des Projekts nicht ausführen. Die statische Prüfung und die lauffähigen Checks sind grün.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
