---
id: TASK-128
title: >-
  Document the JWT access token requirement and redirect to login on a failed
  refresh
status: Done
assignee:
  - smith
created_date: '2026-12-18 19:28'
updated_date: '2026-12-19 00:37'
labels: []
milestone: m-4
dependencies: []
type: feature
ordinal: 243000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Follow-up of TASK-83 (decision C). The role detection stays fail-closed: an access token that is not a readable JWT must never grant roles. Two gaps remain: (1) the deployment requirement that the IdP issues readable JWT access tokens is not documented; (2) a failed refresh currently destroys the session with a 401 loop instead of sending the user to the login page with a return URL.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The deployment requirement that the IdP issues readable JWT access tokens is documented
- [x] #2 A failed refresh redirects to the login page with a return URL instead of silently destroying the session
- [x] #3 Tests cover the redirect and the documented fail-closed behaviour
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 00:37
---
Merged via PR #97 (4d13597). AC1 documented in docs/security-architecture.md; AC2 redirect to login with return URL on a failed refresh (/api/ keeps 401); AC3 covered by BffSessionRefreshRedirectTest (2/2) and 52 session tests, all green.
---
<!-- COMMENTS:END -->
