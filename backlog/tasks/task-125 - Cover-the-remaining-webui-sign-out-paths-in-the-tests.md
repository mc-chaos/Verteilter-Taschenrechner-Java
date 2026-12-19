---
id: TASK-125
title: Cover the remaining webui sign-out paths in the tests
status: Done
assignee: []
created_date: '2026-12-18 06:55'
updated_date: '2026-12-18 08:45'
labels:
  - m4
dependencies: []
ordinal: 240000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Judge F4 (TASK-107): all three new sign-out tests trigger the sign-out only via the session poll (tests/unit/webui/signout-resets-form-and-stale-responses.test.mjs:236, 286, 319). The other sign-out paths (calculate 401, loadHist 401, logout without CSRF, refresh network error) stay untested. Extend the tests so each path asserts the form reset and the epoch guard.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:45
---
Merged via PR #87 (M4/task-125-webui-signout-paths → main), merge commit 95bab98.
---
<!-- COMMENTS:END -->
