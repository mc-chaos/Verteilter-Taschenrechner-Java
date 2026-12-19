---
id: TASK-60
title: Decide how to handle the refresh token nbf skew
status: Done
assignee:
  - Mensch
created_date: '2026-12-14 08:36'
updated_date: '2026-12-14 14:17'
labels: []
dependencies: []
type: task
ordinal: 144000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-34.7.6.1 found (F1) that a freshly issued refresh token has nbf = iat + 2520 s, which is later than the proactive refresh threshold of 1800 s before access expiry. With nbf enforced, the proactive refresh is rejected with "Token is not valid yet". The proof ran with DISABLE_REFRESH_TOKEN_NBF=true on a separate proof IdP; the project IdP was not changed. Decide: (a) lower or disable the nbf skew in the IdP configuration, (b) raise the proactive threshold above the skew, (c) let the BFF handle the not-valid-yet error and retry, and document the choice in the fine concept.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Decision recorded in the task
- [x] #2 Fine concept updated accordingly
- [x] #3 Proof repeated with the decision applied
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-14 14:15
---
Decision (human, 2026-12-14): the proof of silent refresh stays at unit level; the browser AC is documented as dropped.
---

author: chronicler
created: 2026-12-14 14:16
---
Fine concept updated (chronicler, worktree M4/task-34-authentication, uncommitted): docs/fein-konzept-m4-anmeldung-und-token.md sections 2.4, 5 (VC-1) and 7 now record the 2026-12-14 human decision - silent-refresh proof stays at unit/BFF level (34.7.6.1, VC-1), browser AUTH-REFRESH-CC (34.7.10.2) documented as dropped, framing IdP access-token lifetime 3600 s and refresh-token nbf=iat+2520 s vs 1800 s proactive threshold, project IdP unchanged. CHANGELOG.md Unreleased/Changed entry added.
---

author: chronicler
created: 2026-12-14 14:17
---
AC3 closed under the 2026-12-14 decision, not by a browser run: with the decision applied, the silent-refresh proof stands at unit/BFF level (TASK-34.7.6.1, Done, VC-1 proof incl. disclosed DISABLE_REFRESH_TOKEN_NBF=true on the separate proof IdP) and the browser repetition AUTH-REFRESH-CC is dropped/documented. No new browser proof was run by chronicler and none is claimed. Setting Done because AC1-AC3 are now fulfilled under that decision.
---
<!-- COMMENTS:END -->
