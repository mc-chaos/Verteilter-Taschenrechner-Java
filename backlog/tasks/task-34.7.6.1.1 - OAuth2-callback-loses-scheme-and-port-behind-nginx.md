---
id: TASK-34.7.6.1.1
title: OAuth2 callback loses scheme and port behind nginx
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 12:30'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.6.1
type: bug
ordinal: 150000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
After the IdP login the BFF callback redirects to http://localhost/... instead of https://localhost:8443/... Scheme and port are lost behind nginx; no token request reaches the IdP. Likely forwarded-header handling (nginx X-Forwarded-* and/or Spring forward-headers-strategy).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The OAuth2 callback redirect uses https and port 8443
- [x] #2 The browser login completes and a token request reaches the IdP
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 12:37
---
Fix: nginx forwards X-Forwarded-Proto/Host/Port for /api/, /oauth2/, /login/ and /logout; the frontend sets server.forward-headers-strategy=framework. Proof: nginx -t on the new config exits 0; a scratch check (tests/m4 AppHarness, not committed) against /login/oauth2/code/rauthy?error with the fixed config yields Location https://localhost:8443/oauth2/authorization/rauthy?error, without the headers http://localhost:<port>/oauth2/authorization/rauthy?error; the running pre-fix stack returns http://localhost/oauth2/authorization/rauthy?error. AC2 stays open: it needs a rebuilt frontend/webui image and a real IdP login in the browser. Files: services/webui/nginx.conf, frontend/src/main/resources/application.yml.
---

author: orchestrator
created: 2026-12-14 14:53
---
Nachweis (Auftrag): Browser-Login grün (tests/e2e/m4/run.sh browser, Commit bea3f9d auf M4/task-34-authentication). Damit ist belegt: Callback nutzt https+Port 8443 (AC1, bereits geprüft) und der Browser-Login schließt ab / Token-Request erreicht den IdP (AC2). Kommentar #1 hatte AC2 noch offen gelassen, weil der reale Browser-Login damals fehlte.
---
<!-- COMMENTS:END -->
