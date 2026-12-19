---
id: TASK-54
title: Decide the user access token lifetime of the frontend session
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 17:55'
updated_date: '2026-12-13 18:37'
labels: []
milestone: m-4
dependencies: []
type: task
ordinal: 135000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The human decision H5 of 2026-12-13 fixed the token lifetimes as design values. The design document docs/design-login-and-token-propagation.md keeps 3600 seconds for the user access token of the frontend session, while the fine concept docs/fein-konzept-m4-anmeldung-und-token.md fixes 300 seconds for it and calls this a narrowing of the spike observation. A lane may not silently change a design value that the human confirmed. Option A, recommended: keep the human decision H5 and set the user access token lifetime to 3600 seconds; the 300 seconds stay for exchange tokens, service tokens, cleanup tokens and the OTLP token. Option B: narrow the user access token to 300 seconds, record it as a new human decision, and update the design document and H5 accordingly; this shortens the window in which a stolen access token is usable but increases the number of silent refreshes. The refresh token lifetime of 3600 seconds and the absolute session bound of 8 hours from TASK-47 are not part of this decision.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 AC1 The human selects one option.
- [x] #2 AC2 The selected lifetime is recorded in the design document and in the fine concept.
- [x] #3 AC3 The verification condition VC-2 proves the selected lifetime.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-13 18:37
---
The human selected Option A on 2026-12-13: the user access token lifetime of the frontend session stays at 3600 seconds. The design document and H5 are unchanged. The 300 seconds stay for exchange tokens service tokens cleanup tokens and the OTLP token.
---
<!-- COMMENTS:END -->
