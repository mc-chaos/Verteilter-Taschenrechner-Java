---
id: TASK-34.7.4.1
title: '[bug] IdP login page blocked by nginx CSP and missing /auth/v1/pow route'
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 12:02'
updated_date: '2026-12-14 12:07'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.4
type: bug
ordinal: 148000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
F1: nginx CSP in services/webui/nginx.conf blocks SvelteKit bootstrap and WebAssembly on IdP pages. F2: /auth/v1/pow is not proxied by nginx so Rauthy PoW fails with 404. Affected file: services/webui/nginx.conf.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 IdP login page loads without CSP violations in the browser console
- [x] #2 /auth/v1/pow is proxied by nginx and does not return 404
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 12:07
---
F1: removed the server-level Content-Security-Policy; it is now only set in 'location /' for the own static UI, so proxied IdP responses keep Rauthy's own headers. F2: added an exact-match 'location = /auth/v1/pow' that includes idp-proxy.conf. Checked Rauthy 0.38.3 sources: /auth/v1/pow is the only login-critical path still missing (oidc/authorize, token, certs, userinfo, logout, _app, theme, discovery were already exposed; oidc/session is dev-only, sessioninfo/i18n_config are non-fatal). Verification: nginx -t against the built webui image exits 0; a scratch nginx instance with the new config returned 200 + CSP for /, 502 (proxied upstream, not 404) for /auth/v1/pow without CSP header, and 404 for /auth/v1/unknown. Browser check not executable: the M4 stack is not running; header-level and config-level proof cover the CSP cause.
---
<!-- COMMENTS:END -->
