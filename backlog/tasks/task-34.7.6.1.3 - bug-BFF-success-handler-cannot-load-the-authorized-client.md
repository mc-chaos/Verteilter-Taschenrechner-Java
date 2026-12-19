---
id: TASK-34.7.6.1.3
title: '[bug] BFF success handler cannot load the authorized client'
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 13:11'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.6.1
type: bug
ordinal: 153000
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 the OAuth2 callback completes without HTTP 500
- [x] #2 the success handler finds the authorized client of the session
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 13:13
---
Root cause: Spring Security 7 defaults the OAuth2 login filter to AuthenticatedPrincipalOAuth2AuthorizedClientRepository(InMemoryOAuth2AuthorizedClientService) when no OAuth2AuthorizedClientRepository bean exists, while BffLoginSuccessHandler got a separate HttpSessionOAuth2AuthorizedClientRepository instance, so loadAuthorizedClient returned null. Fix: single HttpSessionOAuth2AuthorizedClientRepository bean (SecurityConfig.authorizedClientRepository), injected into the filter chain and shared by filter and success handler. BFF session mechanism unchanged. Files: frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/config/SecurityConfig.java. Tests: ./mvnw -o -pl frontend test -Dtest=BffSessionWebTest (exit 0, 5/5), plus FrontendSecurityTest, BffSessionServiceTest, SessionPolicyTest, BrowserSessionTokenExchangeTest, SecurityContextUserTokenProviderTest, SoapSessionExchangeWebTest (exit 0, 31/31). AC1/AC2 remain open: the browser callback proof is the Prover lane's evidence, no local test exercises the OAuth2 callback.
---

author: orchestrator
created: 2026-12-14 14:53
---
Nachweis (Auftrag): Callback liefert 303 statt 500 (Browser-Login grün, tests/e2e/m4/run.sh browser, Commit bea3f9d auf M4/task-34-authentication). AC1 belegt (kein HTTP 500). AC2 belegt, weil der Success-Handler den authorized client der Session findet (sonst kein 303-Redirect); Root-Cause-Fix: ein gemeinsames HttpSessionOAuth2AuthorizedClientRepository-Bean (Task-Kommentar #1).
---
<!-- COMMENTS:END -->
