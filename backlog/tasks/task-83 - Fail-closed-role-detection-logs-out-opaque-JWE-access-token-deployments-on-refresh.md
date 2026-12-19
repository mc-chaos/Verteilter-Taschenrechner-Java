---
id: TASK-83
title: >-
  Fail-closed role detection logs out opaque/JWE access token deployments on
  refresh
status: Done
assignee:
  - Mensch
created_date: '2026-12-15 20:05'
updated_date: '2026-12-18 19:28'
labels:
  - decision
  - auth
  - m4
dependencies: []
type: task
ordinal: 198000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Risk R1 from the TASK-69 review: every refresh whose access token is not a readable JWT destroys the session (401, re-login). Covered by TASK-69's mandate, but a product decision: should opaque/JWE access tokens be supported (alternative role source), or is forced logout acceptable?
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-18 19:28
---
Human decision (C): document the deployment requirement that the IdP issues readable JWT access tokens, keep the fail-closed role detection, and on a failed refresh redirect to the login page with a return URL instead of silently destroying the session. Implementation tracked in a follow-up task.
---
<!-- COMMENTS:END -->
