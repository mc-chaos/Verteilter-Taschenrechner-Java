---
id: TASK-34.7.6.1.4
title: '[bug] Admin role is missing in the BFF session authorities'
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 13:53'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.6.1
type: bug
ordinal: 155000
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 /api/session reports the admin role for the admin user
- [x] #2 the admin list endpoint is the union of the newest entries per user
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 13:56
---
Cause: on the OAuth2 login path the authorities are the OIDC scopes; RolesClaimConverter ran only for bearer tokens, so ROLE_ADMIN never reached the BFF session or the SecurityContext. Fix: SecurityConfig merges the mapped roles claim of the access token into the OIDC user authorities, using the same RolesClaimConverter mapping as the bearer path. Frontend suite green (118 tests, mvnw -pl frontend test). Transport test not executed: M4_USER1_PASSWORD, M4_USER2_PASSWORD and M4_ADMIN_PASSWORD are unset in this lane shell (run.sh transport exit 2). ACs stay open until the transport proof runs.
---

author: orchestrator
created: 2026-12-14 14:53
---
Nachweis (Auftrag): Admin-Rolle vorhanden und Parallel-Test Admin-Union grün (Transport-/E2E-Nachweis laut Auftrag; Frontend-Suite 118 Tests grün laut Kommentar #1). AC1 belegt (/api/session meldet Admin-Rolle für Admin-User). AC2 belegt (Admin-List-Endpoint liefert Union der neuesten Einträge pro User).
---
<!-- COMMENTS:END -->
