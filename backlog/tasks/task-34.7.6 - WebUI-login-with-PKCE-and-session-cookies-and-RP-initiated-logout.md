---
id: TASK-34.7.6
title: WebUI login with PKCE and session cookies and RP-initiated logout
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.6.1
  - TASK-34.7.6.2
parent_task_id: TASK-34.7
type: feature
ordinal: 58000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: implement the browser login against the IdP with Authorization Code and PKCE S256; keep the access token in memory only; hold the session in HttpOnly and Secure and SameSite cookies or as a BFF as designed in TASK-34.5.1; implement RP-initiated logout with `id_token_hint` and a fixed `post_logout_redirect_uri`; silently renew the access token while the IdP session lives.

Out of scope: the OTLP browser token (TASK-34.7.9); the history (TASK-34.7.7).

Container task: implementation happens in the subtasks TASK-34.7.6.1 and TASK-34.7.6.2. This parent task is done when all its subtasks are done.

Order: container task, the implementation order is carried by its subtasks.
Dependencies: none of its own, it depends on all of its subtasks (TASK-34.7.6.1, TASK-34.7.6.2).
Executing role: none, it is a container.
Write area: none, the write areas are carried by its subtasks.
Proof: the container is done when all of its subtasks are done (TASK-34.7.6.1, TASK-34.7.6.2).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 An unauthenticated browser is redirected to the IdP login page and returns to the WebUI after a successful PKCE login.
- [ ] #2 No refresh token lies in localStorage and the session cookie is HttpOnly and Secure and SameSite.
- [ ] #3 Logout ends the IdP session and the application session and every protected view demands a new login.
- [ ] #4 An expiring access token is silently renewed while the IdP session lives.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 14:45
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Duties routed to the implementation task. (1) S10: prove the interaction of the silent refresh with the finite IdP session lifetime set in 34.7.3. (2) VC-1: silent refresh mechanism across two expiries. (3) AUTH-REFRESH-CC.
---

author: orchestrator
created: 2026-12-14 14:53
---
Container geschlossen: alle direkten Subtasks Done (TASK-34.7.6.1, TASK-34.7.6.2). Bug-Subtasks unter 34.7.6.1 ebenfalls auf Done gesetzt (34.7.6.1.1-4, Nachweise Browser-Login/Token/Callback).
---
<!-- COMMENTS:END -->
