---
id: TASK-112
title: Harden the ended-session tracking of the BFF service
status: Done
assignee: []
created_date: '2026-12-17 19:56'
updated_date: '2026-12-18 08:05'
labels:
  - m4
dependencies: []
ordinal: 227000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-103 review (PASS, non-blocking F1/F2): F1 - ENDED_SESSIONS[stripe] = httpSession keeps a strong reference to token-bearing HttpSession objects alive until a later request of the same session reads it (normally never), up to 64 invalidated sessions including access/refresh tokens until process end. Use a weak reference or clear the slot on any stripe access, validated by a unit test that the slot no longer strongly references the session after destroy. F2 - endSession ends the session itself but does not register ENDED_SESSIONS, so a follow-up request reports DESTROYED; destroy reports ABSENT when invalidate() throws because the container already ended the session. Either register consistently in endSession or narrow the javadoc to the ensureFresh path.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:05
---
Merged via PR #80 (M4/task-112-bff-ended-session → main), merge commit ab33da5.
---
<!-- COMMENTS:END -->
