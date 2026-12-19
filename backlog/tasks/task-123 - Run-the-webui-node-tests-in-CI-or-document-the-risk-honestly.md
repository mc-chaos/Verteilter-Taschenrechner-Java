---
id: TASK-123
title: Run the webui node tests in CI or document the risk honestly
status: Done
assignee: []
created_date: '2026-12-17 21:24'
updated_date: '2026-12-18 08:42'
labels:
  - m4
dependencies: []
ordinal: 238000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-118 review (F2): docs/quality.md and the TASK-118 description claim CI covers the webui JS gate when node is missing, but .github/workflows/ci.yml runs only Maven, no workflow calls node --test. Either add a CI step that runs the webui tests (with actions/setup-node pinned by SHA, as in TASK-106) or document R1 honestly as an open risk without CI compensation. Validate with grep -r 'node --test' .github/ returning a hit (or the corrected docs text). Note: ci.yml is also touched by TASK-106, coordinate the merge order.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:42
---
Already satisfied by TASK-106 on main: ci.yml runs node --test tests/unit/webui/*.test.mjs (line 41), documented in docs/testing.md, yamllint green. Verified in worktree M4/task-123-webui-tests-ci at 9995303 – no change needed, no PR.
---
<!-- COMMENTS:END -->
