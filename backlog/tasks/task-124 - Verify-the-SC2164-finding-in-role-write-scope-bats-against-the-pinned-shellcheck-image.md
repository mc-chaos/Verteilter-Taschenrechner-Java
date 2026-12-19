---
id: TASK-124
title: >-
  Verify the SC2164 finding in role-write-scope bats against the pinned
  shellcheck image
status: Done
assignee: []
created_date: '2026-12-17 21:41'
updated_date: '2026-12-18 06:44'
labels:
  - m4
dependencies: []
ordinal: 239000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Side finding from TASK-121: local shellcheck 0.11.0 reports SC2164 in tests/unit/role-write-scope.bats:38 (pre-existing on main, not touched by the M4 branches). The CI pins shellcheck v0.12.0 in .github/workflows/shellcheck.yml. Verify whether the pinned image reports the finding too; if yes, fix it (tests/ belongs to prover) or add it to the baseline deliberately; if no, document why the local version differs. Without Docker the pinned image cannot be reproduced locally.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: fast-generic
created: 2026-12-18 06:43
---
Befund (fast-generic): Gepinntes Image koalaman/shellcheck:v0.12.0@sha256:58f379f5dc85dd049c9795f66706745f7cf9c8638f5149f4a5b87c0d42de4149 (aus origin/main:.github/workflows/shellcheck.yml:39; lokal fehlt .github/workflows/shellcheck.yml) meldet SC2164 für origin/main:tests/unit/role-write-scope.bats:38 NICHT. podman run (korrekte Args, ohne doppeltes 'shellcheck'-Entrypoint-Arg): Exit 0, keine Ausgabe. Vergleich lokal: shellcheck 0.11.0 meldet /tmp/opencode/role-write-scope.bats:38:2 SC2164 (cd ohne || exit/return), Exit 1. Abweichung: Versionsunterschied lokal 0.11.0 vs gepinnt 0.12.0; 0.12.0 meldet den Fall nicht. Keine Korrektur in tests/ nötig (gepinntes CI-Image ist maßgeblich). Hinweis: wörtlicher Befehl aus Auftrag mit extra 'shellcheck'-Arg scheiterte am Entrypoint (Exit 2, 'openBinaryFile: does not exist'); korrigierter Lauf siehe oben.
---

author: fast-generic
created: 2026-12-18 06:44
---
Verdict: no code fix needed. The pinned CI image koalaman/shellcheck:v0.12.0@sha256:58f3...4149 reports no SC2164 for origin/main:tests/unit/role-write-scope.bats:38 (podman run, exit 0, no output). Only the local shellcheck 0.11.0 reports the warning (exit 1). The CI pin is authoritative; the local version is simply older. Reopen only if the pin changes.
---
<!-- COMMENTS:END -->
