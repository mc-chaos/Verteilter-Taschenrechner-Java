---
id: TASK-47
title: Decide the absolute session bound for the M4 login sessions
status: Done
assignee:
  - '@Mensch'
created_date: '2026-12-13 15:27'
updated_date: '2026-12-19 02:39'
labels: []
milestone: m-4
dependencies: []
type: task
ordinal: 106000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The fine concept for M4 fixes the access token lifetime at 300 seconds and a rolling refresh token lifetime of 3600 seconds. Open is the absolute bound of the identity provider session and of the application session. Option A, recommended: an absolute bound of 8 hours for both sessions, with an idle timeout of 3600 seconds; every refresh restarts the rolling window but never the absolute bounds. Option B: no absolute bound, purely rolling refresh, so a session can be renewed indefinitely. Option C: an absolute bound of 24 hours. The choice affects how long a stolen session stays usable and how often users must log in again. The token lifetimes are not part of this decision.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The human selects one option.
- [x] #2 The selected bound is recorded in the fine concept for login and token propagation.
- [x] #3 The value is applied by the identity provider bootstrap task and proven by the login task.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 15:37
---
Entered by the backlog lane on behalf of the orchestrator; records the decision of the human of 2026-12-13. | Verbatim answer of the human: T47: 8h. The human selects option A: an absolute bound of 8 hours for the identity provider session and for the application session, with an idle timeout of 3600 seconds; every refresh restarts the rolling 3600 second window but never the absolute bounds. Remaining work: record the value in the fine concept for login and token propagation, apply it in the identity provider bootstrap task and prove it in the login task.
---

author: orchestrator
created: 2026-12-19 02:39
---
AC2/AC3 already satisfied on main: the fine concept records the 8 h absolute bound (docs/fein-konzept-m4-anmeldung-und-token.md:671, §2.1), the IdP bootstrap applies it (config/idp/rauthy.cfg:68-70 session_lifetime 28800; TASK-34.7.3.1) and the login task proves it (SessionPolicy.java:21, SessionPolicyTest, BffSessionServiceTest:704; TASK-34.7.6.1). No code change needed.
---
<!-- COMMENTS:END -->
