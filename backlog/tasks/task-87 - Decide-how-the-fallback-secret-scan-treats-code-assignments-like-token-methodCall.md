---
id: TASK-87
title: >-
  Decide how the fallback secret scan treats code assignments like token =
  methodCall()
status: Done
assignee:
  - Mensch
created_date: '2026-12-15 21:31'
updated_date: '2026-12-18 19:35'
labels:
  - decision
  - quality
dependencies: []
type: task
ordinal: 202000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
During TASK-78 the fallback secret scan of pre-commit/030-secret-scan flagged the harmless Java line 'refreshToken = session.refreshToken();' via the generic assignment pattern. The variable was renamed to avoid the false positive. Decide: rename convention, an allowlist/pattern refinement in the hook, or document the workaround.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-18 19:35
---
Human decision (B): refine the fallback secret scan pattern so it only flags string literals or high-entropy values instead of method calls/getters; a rename (option A) is only a short-term workaround. The real gitleaks path is unaffected. Follow-up task created for the hook change.
---
<!-- COMMENTS:END -->
