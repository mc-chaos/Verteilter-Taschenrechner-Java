---
id: TASK-34.4.4
title: '[decision] Record session storage in an ADR'
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:22'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
documentation:
  - docs/adr/ADR-013-session-storage.md
parent_task_id: TASK-34.4
type: task
ordinal: 69000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: one accepted ADR records where the session is stored.

Scope: the ADR fixes where the session lies by deciding between the options
named in invariant I4. The ADR fixes that no refresh token lies in
`localStorage`. The ADR fixes that the access token stays in memory. The ADR
records RP-initiated logout with `id_token_hint` and a fixed
`post_logout_redirect_uri`. The ADR phrases silent refresh as an intent with
a verification condition and not as proven behaviour in line with condition
C5 and finding R6. The task links the ADR file via `--doc` and the ADR names
TASK-34.4.4 back.

Out of scope: implementation of the WebUI session handling belongs to story
34.7. The detailed browser session design belongs to story 34.5. Storing a
refresh token in `localStorage` is out of scope. Claiming silent refresh as
proven behaviour is out of scope.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The ADR file exists under docs/adr/ following the naming pattern of the ADR index.
- [x] #2 The ADR has the status accepted.
- [x] #3 The ADR names TASK-34.4.4 as its triggering task.
- [x] #4 The ADR is linked in the ADR index in docs/adr/README.md.
- [x] #5 The ADR fixes the browser-side guardrails of invariant I4 by keeping the access token in memory and forbidding refresh tokens in localStorage. The concrete session storage is not fixed in this ADR and is explicitly assigned to Story 34.5.
- [x] #6 The ADR records RP-initiated logout with id_token_hint and a fixed post_logout_redirect_uri and phrases silent refresh as intent with a verification condition.
<!-- AC:END -->
