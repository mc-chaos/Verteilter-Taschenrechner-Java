---
id: TASK-121
title: Fix the shellcheck findings in the security and m4 test scripts
status: Done
assignee: []
created_date: '2026-12-17 20:34'
updated_date: '2026-12-18 07:47'
labels:
  - m4
dependencies: []
ordinal: 236000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The TASK-107 test gate ran shellcheck against a stale local main and found pre-existing issues in files unrelated to TASK-107: tests/m4/run.sh:19 SC2164 (cd without || exit), tests/security/api_token_checks.sh:13 SC2164, tests/security/mtls_negative.sh:213 SC2016 (info). Fix cd with || exit and review the SC2016 expression. Validate with shellcheck on each file.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: validator
created: 2026-12-17 21:44
---
Test: PASS (final, HEAD 2cc71e7). Worktree clean; shellcheck on all three scripts exits 0; bash -n per file exits 0; shellcheck.yml YAML valid; the two dead SC2164 baseline entries removed, no other entries touched; diff limited to 4 files (shellcheck.yml, tests/m4/run.sh, tests/security/api_token_checks.sh, tests/security/mtls_negative.sh).
---

author: paladin
created: 2026-12-17 21:45
---
Review: PASS (paladin). cd ... || exit 1 correctly placed (success semantics unchanged, failure now aborts instead of continuing in a foreign directory); the SC2016 disable is justified and minimal (intentional single quotes for subshell expansion, no real error masked); nothing else changed. F1 (stale shellcheck baseline entries in .github/workflows/shellcheck.yml) was fixed in-task by warden (commit 2cc71e7). N1 (mkdir before the cd guard) is pre-existing and harmless.
---

author: judge
created: 2026-12-18 06:58
---
Judge: PASS – Diff origin/main..HEAD (HEAD 2cc71e7, Worktree worktrees/M4/task-121) deckt alle drei in der Beschreibung genannten Befunde ab. F1 (SC2164 tests/m4/run.sh:19) behoben durch cd "$WT_ROOT" || exit 1; F2 (SC2164 tests/security/api_token_checks.sh:13) ebenso; F3 (SC2016 tests/security/mtls_negative.sh) durch begründetes, minimales '# shellcheck disable=SC2016' direkt vor der betroffenen Zuweisung (Einzelquotes sind beabsichtigt für die Expansion in der sh -c Subshell). F4 aus dem Review (tote Baseline-Einträge in .github/workflows/shellcheck.yml) in 2cc71e7 entfernt, ausschließlich die zwei veralteten Zeilen. Selbst geprüft: shellcheck auf allen drei Dateien rc=0, bash -n je Datei rc=0, shellcheck.yml via PyYAML ladbar, Worktree clean, Diff nur 4 Dateien, keine neuen TODO-Kommentare. Restrisiko R1: lokale ShellCheck-Version 0.11.0 vs. CI v0.12.0; das CI-Baseline-Matching ist zeilengenau, ein neuer 0.12.0-Befund würde den Check rot machen statt still durchzugehen. Keine offenen Auflagen.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
