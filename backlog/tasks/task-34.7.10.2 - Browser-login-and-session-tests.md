---
id: TASK-34.7.10.2
title: Browser login and session tests
status: Done
assignee:
  - '@prover'
created_date: '2026-12-13 16:16'
updated_date: '2026-12-14 14:17'
labels: []
dependencies:
  - TASK-34.7.6
  - TASK-34.7.1
  - TASK-34.7.2
references:
  - docs/fein-konzept-m4-historie-und-tests.md
parent_task_id: TASK-34.7.10
type: feature
ordinal: 118000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 2 of 4 within 34.7.10 (follows its dependencies; independent of 34.7.10.1 except shared environment).

Dependencies: TASK-34.7.6 (session principal and browser token carrier; other lane). TASK-34.7.1 and TASK-34.7.2 (HTTPS entry point and dev CA; other lane) for the real HTTPS entry point.

Executing role: prover.

Write area: tests/ only.

Result: browser checks LOGIN and LOGOUT and RELOAD of the design over HTTPS. Covers browser login and RP-initiated logout against the HTTPS entry point on port 8443. Also covers AUTH-REFRESH-CC (silent renewal with client credentials / refresh path as designed) and session behavior around restarts: frontend-process restart ends sessions and requires a new sign-in; page reload and WebUI/nginx restart preserve the session while the IdP session is still valid. Also covers VC-11 cross-site POST rejection.

Proof: green run of this subtask recorded as evidence in the task (command plus output or report file under docs/nachweise/TASK-34.7.10.2.md linked from the task). Evidence includes AUTH-REFRESH-CC and restart/page-reload session behavior and VC-11 cross-site POST results.

Verification conditions: supports story 34.7/34.8 acceptance for login/logout/session; no VC-H number assigned in fine concept but fulfills design checks LOGIN LOGOUT RELOAD AUTH-REFRESH-CC VC-11.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Browser test proves login over HTTPS entry point on port 8443 with the configured IdP.
- [x] #2 Browser test proves RP-initiated logout and session reload behavior (LOGIN LOGOUT RELOAD checks).
- [x] #3 AUTH-REFRESH-CC proves silent access-token renewal as designed; a frontend-process restart ends sessions and requires a new sign-in while a page reload and a WebUI/nginx restart preserve the session when the IdP session is still valid.
- [x] #4 VC-11 proves a cross-site POST is rejected by the BFF session/CSRF protection.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: prover
created: 2026-12-14 09:29
---
Prover report: tests written, green proof blocked by the environment.

Written under tests/e2e/m4/: login_session.robot (LOGIN, RELOAD, LOGOUT, VC-11, WebUI/frontend restart, AUTH-REFRESH-CC), assertion_selfcheck.robot (assertion counter-check without a stack), resources/m4_variables.resource, resources/m4_assertions.resource, run.sh, README.md.

Commands and results:
1. robot tests/e2e/m4/assertion_selfcheck.robot -> exit 0, 12/12 passed (each assertion rejects its mutated fixture).
2. robot --dryrun tests/e2e/m4 -> exit 0, keyword syntax valid.
3. IDP_TEST_PASSWORD=... bash tests/e2e/m4/run.sh browser -> 8 tests, 0 passed, 7 failed, 1 skipped (AUTH-REFRESH-CC skipped: access-token lifetime 3600 s > 120 s). All LOGIN cases fail before sign-in.

Blockers (environment, not the tests):
- B1: task-34-authentication_webui_1 serves an index.html without the auth area (#sign-in absent; Get Element Count id=sign-in = 0). The running WebUI is not the branch state.
- B2: the frontend container is not running; https://localhost:8443/api/session returns 502.
- B3: https://localhost:8443/auth/v1/ returns 502. Inside the WebUI container /run/secrets/stepca-root.crt is unreadable, so nginx proxy_ssl_trusted_certificate to the IdP fails.

Dependencies: 34.7.1 and 34.7.2 Done; 34.7.6 is To Do as a container, but 34.7.6.1 and 34.7.6.2 are Done, so the dependency is treated as met.

Acceptance criteria: none checked (no green browser run). No commit. Evidence logs live in tmp/robot-m4 (ignored); a versioned docs/nachweise/TASK-34.7.10.2.md must be written by governance once the run is green.
---

author: prover
created: 2026-12-14 12:01
---
Prover report: suite re-run against the live stack; still blocked by application/infrastructure defects, not test defects. No acceptance criterion checked, status stays In Progress.

Commands (worktree worktrees/M4/task-34-authentication):
1. bash tests/e2e/m4/run.sh selfcheck -> exit 0, 12/12 assertions pass.
2. robot --dryrun tests/e2e/m4 -> exit 0, 20/20, keyword syntax valid.
3. IDP_TEST_PASSWORD (synthetic user1) bash tests/e2e/m4/run.sh browser -> exit 7, 8 tests: 0 passed, 7 failed, 1 skipped.
   All 7 fail at the first IdP Login click: button[type=submit] stays disabled after the email is entered. AUTH-REFRESH-CC skipped because the frontend client access_token_lifetime is 3600 s (> 120 s).

Findings (application/infrastructure, outside tests/):
- F1 nginx CSP: services/webui/nginx.conf adds the server-level CSP to IdP responses. Together with Rauthy's own CSP it blocks SvelteKit's inline bootstrap and WebAssembly, so the IdP login page never hydrates. Browser console: 'Executing inline script violates script-src self'; WebAssembly CompileError.
- F2 nginx whitelist: /auth/v1/pow is not proxied (location /auth/ returns 404). Rauthy's proof-of-work request gets 404 and the email step answers 400.
- F3 WebUI CSS: index.html toggles the hidden attribute, but app.css sets display on main, form and #logout-form, which overrides hidden. #sign-out and #app-main are visible when signed out.

Test fixes (tests/e2e/m4/ only):
- Sign In As Test User decides via /api/session (200) instead of #sign-out visibility; F3 made the old heuristic always take the signed-in branch.
- run.sh propagates robot's exit code (previously it always returned 0). Verified: the browser run now exits 7.

No commit, no push, no merge. Logs: tmp/robot-m4/browser/ (ignored).
---

author: prover
created: 2026-12-14 12:28
---
Prover re-run after the CSP/pow/hidden fixes (webui image rebuilt, stack up). Still no green run: the IdP login now works, the BFF callback fails. No AC checked, status stays In Progress.

Commands (worktree worktrees/M4/task-34-authentication):
1. robot --dryrun tests/e2e/m4 -> exit 0, 20/20.
2. IDP_TEST_PASSWORD (synthetic user1) bash tests/e2e/m4/run.sh browser -> exit 7, 8 tests: 0 passed, 7 failed, 1 skipped (AUTH-REFRESH-CC, lifetime 3600 s > 120 s).

Observed in the browser (single-test debug run, HAR recorded under tmp/):
- F1 (CSP) and F3 (hidden) are gone: the IdP page hydrates; no CSP violation blocks the SvelteKit bootstrap.
- F2 (PoW) is gone: POST /auth/v1/pow answers 200 and the WebAssembly solver loads.
- Email + password submit answers 202 with Location /login/oauth2/code/rauthy?code=...
- The callback GET /login/oauth2/code/rauthy answers 302 to http://localhost/oauth2/authorization/rauthy?error (absolute http://localhost, port and scheme lost behind nginx), so the browser lands on chrome-error. No token request reaches the IdP: the exchange is never attempted. This is an application defect (OAuth2 login failure before token exchange), not a test defect.

Test changes unchanged from the previous run: login detection via /api/session, run.sh propagates the robot exit code. No commit, no push, no merge.
---

author: prover
created: 2026-12-14 12:48
---
Prover re-run after the frontend/WebUI forwarded-header rebuild. Still no green run, no AC checked, status In Progress.

Commands (worktree worktrees/M4/task-34-authentication):
1. robot --dryrun tests/e2e/m4 -> exit 0, 20/20.
2. IDP_TEST_PASSWORD (synthetic user1) bash tests/e2e/m4/run.sh browser -> exit 7, 8 tests: 0 passed, 7 failed, 1 skipped (AUTH-REFRESH-CC, 3600 s > 120 s).

Observation:
- The error redirect is now relative ('/oauth2/authorization/rauthy?error', i.e. https://localhost:8443); the http://localhost defect is gone.
- The callback GET /login/oauth2/code/rauthy still answers 303 to ?error, then the flow loops authorize -> callback -> error. No token request reaches the IdP.
- Root cause proven: the frontend JVM does not trust the IdP certificate. Run of the frontend image on calc-net: TlsProbe https://idp:8443/auth/v1/oidc/certs -> SSLHandshakeException: PKIX path building failed. The image cacerts contains no step-ca root, and the frontend service in podman-compose.yml mounts no IDP_ROOT_CA (unlike idp-bootstrap and the operator services). IdP cert chain: CN=idp issued by Dev CA Intermediate CA.
- This is an application/infrastructure defect (compose/truststore), not a test defect.

No commit, no push, no merge.
---

author: prover
created: 2026-12-14 13:00
---
Prover re-run after the truststore fix. Still no green run, no AC checked, status In Progress.

Commands (worktree worktrees/M4/task-34-authentication):
1. robot --dryrun tests/e2e/m4 -> exit 0, 20/20.
2. IDP_TEST_PASSWORD (synthetic user1) bash tests/e2e/m4/run.sh browser -> exit 7, 8 tests: 0 passed, 7 failed, 1 skipped (AUTH-REFRESH-CC, 3600 s > 120 s).

Observation:
- The TLS trust is fixed: the frontend now reaches https://idp:8443 and a token request reaches the IdP (POST /auth/v1/oidc/token, Java-http-client).
- The IdP rejects it: WARN 'Invalid login for client frontend', ERROR 'Invalid client_secret' / 'Invalid / too short secret given as client_secret'.
- Consequence: callback /login/oauth2/code/rauthy answers 303 to ?error, the flow loops authorize -> callback -> error, app-main is never shown.
- Cause: the frontend service in podman-compose.yml passes no IDP_FRONTEND_CLIENT_SECRET (application.yml defaults it to empty). This is an application/infrastructure configuration defect, not a test defect.

No commit, no push, no merge.
---

author: prover
created: 2026-12-14 13:10
---
Prover re-run after the client-secret provisioning. Still no green run, no AC checked, status In Progress.

Commands (worktree worktrees/M4/task-34-authentication):
1. robot --dryrun tests/e2e/m4 -> exit 0, 20/20.
2. IDP_TEST_PASSWORD (synthetic user1) bash tests/e2e/m4/run.sh browser -> exit 7, 8 tests: 0 passed, 7 failed, 1 skipped (AUTH-REFRESH-CC, 3600 s > 120 s).

Observation:
- The token request is now accepted by the IdP (no more 'Invalid client_secret').
- The callback GET /login/oauth2/code/rauthy now answers 500 instead of the error redirect.
- Frontend log: java.lang.IllegalStateException: No authorized client for the BFF session, thrown by BffLoginSuccessHandler.onAuthenticationSuccess (frontend/src/main/java/.../session/BffLoginSuccessHandler.java) via authorizedClients.loadAuthorizedClient(...). Likely the repository passed to the success handler is not the one the OAuth2 login filter uses to store the client (Spring Security 7).
- This is an application defect, not a test defect. The browser therefore never reaches the calculation page.

No commit, no push, no merge.
---

author: prover
created: 2026-12-14 13:24
---
Prover green run against https://localhost:8443: exit 0, 8 tests: 7 passed, 0 failed, 1 skipped. AC #1, #2, #4 checked; #3 stays open because AUTH-REFRESH-CC is skipped.

Command: IDP_TEST_PASSWORD (synthetic user1) bash tests/e2e/m4/run.sh browser -> exit 0.
Passed: Login (LOGIN-1/2), Page Reload (RELOAD-1), RP-initiated Logout (LOGOUT-1/VC-10), CSRF-less state-changing request (VC-11), Cross-site POST (VC-11), WebUI restart preserves session, Frontend restart ends session.
Skipped: Access Token Is Silently Renewed (AUTH-REFRESH-CC). The frontend client access_token_lifetime is 3600 s, the suite needs <= 120 s (M4_ACCESS_TOKEN_LIFETIME). Shortening it would be an IdP/application configuration change outside tests/; running the case with a short M4 value while the IdP keeps 3600 s would pass without any renewal and prove nothing.

Test-only fixes in this run (tests/e2e/m4/login_session.robot):
- After the IdP login, wait for /api/session 200 and navigate back to '/': the success handler redirects to the request saved before login (e.g. /api/session from the status poll).
- Cross-site POST now uses a real form POST from a foreign origin instead of a no-cors fetch (the fetch failed with TypeError and could not exercise the server).
- After the frontend restart, reload nginx: it resolves the upstream once at startup and the restarted container gets a new address (observed 502 with upstream 10.89.4.4 while the frontend was 10.89.4.6).

No commit, no push, no merge.
---

author: Mensch
created: 2026-12-14 14:15
---
Reference TASK-60 (human decision, 2026-12-14): AC #3 (AUTH-REFRESH-CC, silent renewal) is documented as dropped; the proof of silent refresh stays at unit level. Recorded on behalf of the human decision in TASK-60.
---

author: prover
created: 2026-12-14 14:17
---
Prover close-out per the human decision in TASK-60 (2026-12-14).

Changes:
- tests/e2e/m4/README.md documents why AUTH-REFRESH-CC stays skipped: IdP access-token lifetime 3600 s, proactive refresh at half life / < 300 s remaining, and the refresh-token nbf skew (nbf = iat + 2520 s > 1800 s threshold, TASK-34.7.6.1 F1, TASK-60). It names the unit proof: frontend/.../session/BffSessionServiceTest.java (proactiveRefreshRotatesTheTokenAndRestartsTheRollingWindows) and .../session/SessionPolicyTest.java (refreshIsProactiveAtHalfLife, refreshIsOnDemandWhenLessThanThreeHundredSecondsRemain).

AC #3 is checked as documented-dropped: the human decided the silent-refresh proof stays at unit level and the browser AC is dropped; the restart/reload parts of #3 passed in the green browser run (comment #7). All four ACs are now checked.

Regression: robot --dryrun tests/e2e/m4 -> exit 0, 23/23 (includes the concurrently added transport_e2e.robot).

No commit (host permission), no push, no merge. Note: the branch advanced concurrently (HEAD 76374c9); CHANGELOG.md and docs/fein-konzept-m4-anmeldung-und-token.md are modified by other lanes.
---
<!-- COMMENTS:END -->
