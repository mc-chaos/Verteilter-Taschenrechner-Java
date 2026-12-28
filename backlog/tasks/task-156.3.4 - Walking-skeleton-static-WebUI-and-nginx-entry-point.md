---
id: TASK-156.3.4
title: 'Walking skeleton: static WebUI and nginx entry point'
status: To Do
assignee: []
created_date: '2026-12-28T15:54:42Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.3.3
references:
  - docs/SPECS.md
  - docs/concept.md
  - docs/architecture.md
parent_task_id: TASK-156.3
type: feature
ordinal: 279000
workflow_history:
  - at: '2026-12-28T15:54:43Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton WebUI slice (TASK-156.3.4): static HTML and vanilla JavaScript served by nginx with the horizontally split layout (top input and current result and bottom history) 500 ms polling up to the 5 s timeout English default and DE/EN toggle nginx as sole entry point proxying /api/ and /otlp/ and injecting the trace tag into the initial HTML; WebUI container image. Skeleton scope excludes M4 TLS and IdP sign-in which follow in a later task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 WebUI is served as static HTML and vanilla JavaScript by nginx and shows top input and result plus bottom history
- [ ] #2 WebUI submits a calculation polls every 500 ms and shows the result or the timeout message after 5 s
- [ ] #3 WebUI supports English default and a DE or EN toggle persisted in localStorage
- [ ] #4 nginx is the sole entry point and proxies /api/ and /otlp/ and injects the escaped trace tag into the initial HTML with cache disabled
- [ ] #5 WebUI container image is defined and unit tests for the JavaScript behavior are green and PR is merged with main synced 0 0
<!-- AC:END -->
