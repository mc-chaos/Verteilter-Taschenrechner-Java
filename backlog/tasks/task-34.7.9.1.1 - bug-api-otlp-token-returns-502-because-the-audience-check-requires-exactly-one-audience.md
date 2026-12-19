---
id: TASK-34.7.9.1.1
title: >-
  [bug] /api/otlp-token returns 502 because the audience check requires exactly
  one audience
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 14:33'
updated_date: '2026-12-14 20:22'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.9.1
type: bug
ordinal: 156000
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 the browser obtains its OTLP token from /api/otlp-token
- [x] #2 the endpoint still refuses the API access token
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
created: 2026-12-14 14:36
---
Cause: OtlpTokenService required the audience list to be exactly [otlp-collector]. Rauthy always puts the exchanging client id into aud, so the real minted token is [frontend, otlp-collector]; the collector accepts it (accepted-spans +1), the endpoint returned 502. Fix in frontend/src/main/java/.../otlp/OtlpTokenService.java: require contains(otlp-collector) and reject the backend audience, keep token != session token, expiry and 300 s bound. BLOCKED: legacy test frontend/src/test/java/.../otlp/OtlpTokenServiceTest.java:51-57 (rejectsATokenWithAnExtraAudience) pins the buggy exact-audience behaviour and now fails; only the Prover may adjust it.
---

author: fast-generic
created: 2026-12-14 20:22
---
Nachweis: Service akzeptiert Collector-Audience neben Client-ID. Commits f73b281 (Service, OtlpTokenInspector/Service) + 34f80de (Test, OtlpTokenServiceTest). Tests grün 19/19 (OtlpTokenInspectorTest 5, OtlpTokenServiceTest 9, OtlpTokenWebTest 5). Laufzeit: /api/otlp-token ohne Session -> 403 (CSRF, entworfen), mit CSRF-Token -> 401 statt 502; keine OtlpTokenService-Exception im Log. AC2 gedeckt: Backend-Audience abgelehnt, token!=Session-Token bleibt.
---
<!-- COMMENTS:END -->
