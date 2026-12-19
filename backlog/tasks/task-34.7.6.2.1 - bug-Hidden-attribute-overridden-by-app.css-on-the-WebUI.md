---
id: TASK-34.7.6.2.1
title: '[bug] Hidden attribute overridden by app.css on the WebUI'
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 12:02'
updated_date: '2026-12-14 12:05'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.6.2
type: bug
ordinal: 149000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
F3: app.css rules for main form and #logout-form override the hidden attribute. In logged-out state #sign-out and #app-main must remain hidden.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 In logged-out state #sign-out is not visible
- [x] #2 In logged-out state #app-main is not visible
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 12:05
---
F3 fixed in services/webui/app.css: appended `[hidden] { display: none !important; }`. The guard is the only !important display declaration, so it beats the normal `main`, `form` and `#logout-form` display rules; in signed-in state nothing changes because the rule only matches elements carrying the hidden attribute. Proof (static cascade check, exit 0): #logout-form (containing #sign-out) and #app-main are set hidden in showSignedOut(); no competing !important display rule exists. No browser run: the running webui serves the baked image and a rebuild would touch the shared stack.
---
<!-- COMMENTS:END -->
