---
id: TASK-34.7.6.2
title: WebUI sign-in and token handling
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:26'
updated_date: '2026-12-14 01:58'
labels: []
dependencies:
  - TASK-34.7.6.1
  - TASK-34.7.9.1
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
parent_task_id: TASK-34.7.6
type: feature
ordinal: 134000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 2 of 2 within 34.7.6 (after 34.7.6.1 and 34.7.9.1).

Dependencies: TASK-34.7.6.1 (BFF login/session/logout server behaviour). TASK-34.7.9.1 (OTLP token mint endpoint).

Executing role: smith.

Write area: services/webui/ only.

Result: sign-in entry point in the WebUI; polling stops on logout; in-memory OTLP token fetch and renewal cycle in the page (no token persisted in browser storage); calculation continues when telemetry token is missing/expired.

Proof: VC-10 (page half: polling stops and protected view requires new login after logout) VC-9 (browser half: in-memory fetch/renewal cycle uses mint endpoint).

Verification conditions: VC-10 (page half) VC-9 (browser half). S11 interaction visible through 429 handling (no telemetry on failure; no user error).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 WebUI provides a sign-in entry point that starts the BFF login flow and shows authenticated state after return.
- [x] #2 On logout the WebUI stops polling and protected views require a new sign-in (page half of VC-10).
- [x] #3 WebUI fetches OTLP token from the mint endpoint and keeps it in memory only; renews silently before expiry; on mint failure or 429 it sends no telemetry and shows no telemetry error to the user.
- [x] #4 No access or refresh or OTLP token is stored in localStorage or sessionStorage.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 01:58
---
Implemented in services/webui/: sign-in link to /oauth2/authorization/rauthy, /api/session polling (stopped on logout), CSRF-protected /logout form, in-memory OTLP token with half-life renewal, 401 retry and silent drop on 401/429/mint failure, nginx routes for /oauth2/, /login/ and /logout. Verified: node --check app.js otel.js (0), frontend mvn test (0), otel.js vm harness 4 scenarios (0). Note: the /api/otlp-token shape from 34.7.9.1 is not in this worktree yet; the page accepts token/access_token and expires_in.
---
<!-- COMMENTS:END -->
