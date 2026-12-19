---
id: TASK-126
title: 'Decision: secret-scan fallback blocks TASK-40.3 commit (4 false positives)'
status: Done
assignee:
  - Mensch
created_date: '2026-12-18 16:35'
updated_date: '2026-12-18 19:37'
labels: []
dependencies: []
references:
  - .githooks/hooks/pre-commit/030-secret-scan
  - docs/tools.md
type: task
ordinal: 241000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The pre-commit hook 030-secret-scan uses its minimal fallback in the worktree (podman gitleaks cannot scan a worktree whose .git is a file). It flags 4 false positives in added Java files (assignment_pattern on lines like `Supplier<String> token = tokenProvider.getIfAvailable();` and `form.add("client_secret", clientSecret);`), so the TASK-40.3 commit in worktrees/M5/task-40-3-otlp-exporters is blocked. No real secrets are involved; compile and test are green.

Options to decide:
A) Install gitleaks locally (project-local, as docs/tools.md foresees "locally or as Podman image") so the real scanner runs and the fallback is not used.
B) Improve the hook so the podman gitleaks image also works in a worktree (mount worktree + common git dir) - warden task, needs approval.
C) Behavior-neutral renames of the 4 flagged Java lines so the fallback pattern no longer matches (smith).

Recommendation: A or B, because C bends product code to a weak regex.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The human selects option A or B or C and the decision is recorded in the task
- [x] #2 The selected unblock path is carried out so TASK-40.3 can be committed without weakening secret detection
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-18 16:53
---
Decision: option A - install gitleaks project-locally under .tools/ so the real scanner runs instead of the minimal fallback.
---

author: orchestrator
created: 2026-12-18 18:39
---
AC2 evidence (2026-12-18): real gitleaks installed project-locally at worktrees/M5/task-40-3-otlp-exporters/.tools/gitleaks (v8.30.1, executable; gitignored via .gitignore:81:.tools/). Real scan in 40.3 worktree with PATH=$PWD/.tools:$PATH: gitleaks git --log-opts="origin/main..HEAD" --redact --no-banner --config /home/sbrechmann/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M5/task-40-3-otlp-exporters/.githooks/gitleaks.toml => 2 commits scanned, ~33630 bytes, no leaks found, EXIT:0. The minimal fallback is no longer the only path for the TASK-40.3 commit.
---

author: Mensch
created: 2026-12-18 19:37
---
Human confirmed: close as Done. Option A carried out - real gitleaks installed project-locally under .tools/ (gitignored), real scan of M5/task-40-3-otlp-exporters origin/main..HEAD: no leaks found (see comment #2).
---
<!-- COMMENTS:END -->
