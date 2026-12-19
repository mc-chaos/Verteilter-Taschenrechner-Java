---
id: TASK-120
title: Harden the sign-out epoch guard of the webui
status: Done
assignee: []
created_date: '2026-12-17 20:34'
updated_date: '2026-12-18 08:11'
labels:
  - m4
dependencies: []
ordinal: 235000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-107 review (PASS, non-blocking F1/F2/F4): F1 showSignedIn (app.js:129-139) sets signedIn and awaits loadCsrf without re-checking epoch/signedIn; a sign-out during that await can be followed by a restarted poll and loadHist. Fix: capture the epoch at entry and return if signedIn is false or the epoch changed. F2 loadCsrf (app.js:118-127) writes csrf unconditionally and can restore the old session token after resetInMemoryTokens; only set it if signedIn still holds. F4 the successful logout submit sets signedIn = false but does not bump the epoch itself (page navigates away; only relevant if navigation fails).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:11
---
Merged via PR #81 (M4/task-120-webui-epoch-guard → main), merge commit f9a9c93.
---
<!-- COMMENTS:END -->
