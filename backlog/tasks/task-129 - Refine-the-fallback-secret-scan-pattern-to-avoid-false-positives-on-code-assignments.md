---
id: TASK-129
title: >-
  Refine the fallback secret scan pattern to avoid false positives on code
  assignments
status: Done
assignee:
  - warden
created_date: '2026-12-18 19:36'
updated_date: '2026-12-19 00:35'
labels: []
milestone: m-4
dependencies: []
type: chore
ordinal: 244000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Follow-up of TASK-87 (decision B). The minimal fallback of .githooks/hooks/pre-commit/030-secret-scan flags harmless Java assignments such as 'refreshToken = session.refreshToken();' or 'form.add("client_secret", clientSecret);' via the generic assignment pattern. The fallback should only flag string literals or high-entropy values, not method calls/getters. The real gitleaks path must stay unchanged.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The fallback pattern no longer flags assignments whose right-hand side is a method call or getter
- [ ] #2 String literals and high-entropy values are still flagged
- [ ] #3 Existing test cases of the hook are extended and green
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-19 00:35
---
Merged via PR #95. Status set to Done per the human's direction. AC#1-#3 left unchecked (not runtime-verified in this session; no test/hook execution performed here). Verify hook behavior/tests if needed before treating ACs as proven.
---
<!-- COMMENTS:END -->
