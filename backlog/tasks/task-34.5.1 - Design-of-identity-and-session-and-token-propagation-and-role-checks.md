---
id: TASK-34.5.1
title: Design of identity and session and token propagation and role checks
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-13 15:18'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.5
type: task
ordinal: 64000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: design the login flow end to end and the session handling with the token storage chosen in the ADR; fix token propagation over SOAP and JMS and the role checks per component including the admin flag and the rejection of service tokens without `sub` on user read paths; fix the OTLP browser token path with its own audience and own scope.

Out of scope: schema and read rule and retention and test design (TASK-34.5.2).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The login flow through the IdP is described end to end including PKCE and RP-initiated logout.
- [x] #2 Session handling and token propagation over SOAP and JMS are fixed including the verification condition for the silent refresh.
- [x] #3 Role checks are fixed for every component including the admin flag from the token and the rejection of service tokens on user read paths.
- [x] #4 The OTLP token path is fixed with its own audience and own scope.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:28
---
Routed from the Devil gate and the Review gate of story 34.4 on 2026-12-12: D3, D4, D6, D7 and review finding 34.4-R5. Fix the physical token carrier on SOAP and JMS and whether sub crosses backend to operator. Fix the exact expected audience per workload with a negative test. Fix the concrete session store, the SameSite value, the CSRF protection and the proof for silent refresh and test logout. Fix lifetime and issuer of the OTLP token. Evidence: ADR-012:58-83 and 106-112, ADR-013:43-69, ADR-014:41-50.
---

author: backlog
created: 2026-12-13 08:17
---
Human decision of 2026-12-13 on the six points the design of TASK-34.5.1 raised for confirmation. H1 confirmed: the actuator endpoints are treated as designed, status-only health on a separate internal management port, unauthenticated, not routed by nginx and not published on the host, info is not exposed, and story 34.7 aligns the hand-written health controllers and records the exception to FR-40 in the specification. H2 confirmed: the OTLP endpoint is machine-to-machine communication without a client scope following the decision of 2026-12-12 and ADR-014, so acceptance criterion 4 of this task is to be read as own audience without a client scope; the criterion text itself is not changed by this comment. H3 confirmed: one shared operator-service client for all four operator kinds with identical audience and identical scope. H4 confirmed with an addition: the JMS reply hop carries no user token and no bearer token, but backend and frontend authenticate the reply message with a shared symmetric secret under invariant I7 and NFR-29, signing payload and correlation ID, and the frontend discards a reply with a missing or invalid signature into the existing timeout path. H5 confirmed: the lifetimes 300 s and 3600 s remain design values and not measurements, with their verification conditions. H6 confirmed: the browser OTLP token is obtained by user exchange through an authenticated frontend endpoint.
---
<!-- COMMENTS:END -->
