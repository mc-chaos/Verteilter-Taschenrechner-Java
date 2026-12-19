---
id: TASK-34.7.5.7
title: Backend operator-service token acquisition and attachment
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 18:09'
updated_date: '2026-12-14 08:15'
labels: []
dependencies:
  - TASK-34.7.3.2
  - TASK-34.7.5.2
parent_task_id: TASK-34.7.5
type: feature
ordinal: 137000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: after TASK-34.7.3.2 (bootstrap/clients/audiences ready) and after TASK-34.7.5.2 (backend JWKS validation / resource-server setup and validator replacement in place); runs in backend/ after SOAP validation is established.

Dependencies: TASK-34.7.3.2 (IdP clients/audiences and bootstrap ready). TASK-34.7.5.2 (backend-side JWKS validation and validator/resource-server setup in place; provides the backend security/OIDC client baseline).

Executing role: smith.

Write area: backend/ only.

Result: the backend acquires a client_credentials token with audience operator-service and scope operator:invoke (Rauthy rejects dots in scope names, finding of TASK-34.7.3.1; lifetime 300 s), caches it in memory, and attaches it to operator-service calls; no user token is used on the service route.

Proof: VC-6 (implementing/calling side): acquired token carries audience operator-service and scope operator:invoke and is attached to operator calls; evidence records token audience and scope. Negative case: missing/failed acquisition does not produce an unauthenticated or user-token operator call.

Verification conditions: VC-6 (implementing side; operator receiving-side validation is TASK-34.7.5.5). FR-50 service-to-service constraint (client_credentials only; no user token on service route).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Backend obtains a client_credentials access token for audience operator-service with scope operator:invoke and lifetime 300 seconds and caches it in memory until expiry.
- [x] #2 Backend attaches the cached service token as Authorization Bearer to every operator-service call and refreshes it before use when expired or missing.
- [x] #3 Token acquisition failure is handled as a failed operator call without fallback to no-token or user-token calls (service-to-service uses only the client token).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-14 00:47
---
smith: Backend service token implemented in backend/ (ClientCredentialsTokenProvider, ServiceTokenProvider, ServiceTokenException; RemoteCalculator attaches Bearer and fails closed; DispatchConfig wiring; application.yml calculator.idp/operator-service). Verification: ./mvnw -pl backend -am test -> exit 0, 65 tests green (new: ClientCredentialsTokenProviderTest 8, RemoteCalculatorServiceTokenTest 3). Focused run of the three calculation suites -> exit 0 (8/3/10). AC#2 and AC#3 proven: cached token attached to every operator call; failed/blank acquisition -> SERVICE_UNAVAILABLE with no HTTP request and no user-token fallback. AC#1 open: acquisition/caching (audience operator-service, scope operator:invoke, 300 s default lifetime) is unit-proven, but a real token cannot be obtained because the backend client secret is not provisioned in compose (no IDP_BACKEND_CLIENT_SECRET) and the backend client's audience permission for operator-service is an IdP config detail; both are outside backend/. Finding F1 for the warden lane. No commit (host permission).
---

author: smith
created: 2026-12-14 08:15
---
smith: AC1 end-to-end proven against the running stack (IdP + own operator instance from backend/operator-service/target/operator-service-1.0.0.jar, named smith-operator-proof, removed afterwards; no foreign container touched). Token mint from https://idp:8443/auth/v1/oidc/token with backend client_credentials, scope operator:invoke, resource=operator-service: HTTP 200, expires_in=300, aud=[backend, operator-service], scope=openid operator:invoke, exp-iat=300, no sub. Operator POST /calculate: valid token -> HTTP 200; no token -> HTTP 401; wrong/invalid token -> HTTP 401. AC#1-#3 checked. No commit (host permission).
---
<!-- COMMENTS:END -->
