---
id: TASK-34.7.5.1
title: Frontend resource server
status: Done
assignee:
  - '@smith'
created_date: '2026-12-13 16:19'
updated_date: '2026-12-13 23:34'
labels: []
dependencies:
  - TASK-34.7.3.2
  - TASK-34.7.6.1
references:
  - docs/fein-konzept-m4-anmeldung-und-token.md
modified_files:
  - frontend/pom.xml
  - frontend/src/main/resources/application.yml
  - services/frontend/Containerfile
  - >-
    frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/HealthController.java
  - >-
    frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/config/SecurityConfig.java
  - >-
    frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/config/FrontendJwtValidators.java
  - >-
    frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/config/RolesClaimConverter.java
  - >-
    frontend/src/test/java/io/github/mcchaos/distributedcalculator/frontend/config/FrontendJwtValidatorsTest.java
  - >-
    frontend/src/test/java/io/github/mcchaos/distributedcalculator/frontend/config/RolesClaimConverterTest.java
  - >-
    frontend/src/test/java/io/github/mcchaos/distributedcalculator/frontend/config/FrontendSecurityTest.java
parent_task_id: TASK-34.7.5
type: feature
ordinal: 123000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Order: 3 of 7 within 34.7.5 (after 34.7.6.1 provides session shapes; can run after 34.7.5.2/34.7.5.5 in parallel where area allows).

Dependencies: TASK-34.7.3.2 (bootstrap/clients/audiences ready). TASK-34.7.6.1 (BFF session shapes for the bearer-protected frontend paths).

Executing role: smith.

Write area: frontend/ only.

Result: frontend acts as resource server with bearer validation demanding exactly audience frontend; roles mapping for bearer tokens; FE-OTLP-NEG (reject any token that also carries otlp-collector on the frontend bearer path); management port isolated.

Proof: VC-2 (behaviour half on frontend) VC-3 (FE-AUD-NEG) VC-13 (validator replacement frontend) VC-16 half (FE-OTLP-NEG) VC-12 (frontend management port). Negative test FE-OTLP-NEG passes. Missing or empty sub on a frontend bearer user-read path yields HTTP 401 (service-token case remains as described).

Verification conditions: VC-2 VC-3 (FE-AUD-NEG) VC-12 VC-13 VC-16 (FE-OTLP-NEG). Missing/empty sub on bearer user path rejected with HTTP 401. SOAP/JMS carrier duties not in this task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Bearer validation requires iss matching public issuer and valid exp and present non-empty sub and audience exactly frontend and typ at+jwt; missing/invalid token or missing/empty sub or wrong audience or wrong typ or id_token as bearer yields HTTP 401 (FE-AUD-NEG).
- [x] #2 A token carrying audience otlp-collector (or also carrying otlp-collector) is rejected on the frontend bearer path (FE-OTLP-NEG).
- [x] #3 Roles from the bearer token are mapped for authorization decisions; service-token handling remains as described by the service-route rules.
- [x] #4 Management/actuator endpoints run on a separate management port not exposed through nginx (frontend part of VC-12) and the validator replacement is in place (VC-13); hand-written /health controllers are aligned with the secured health/management-port behavior (design section 10 point 3).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-13 23:34
---
Implemented by smith in worktree M4/task-34-authentication.

Changes: bearer resource server for the frontend REST API (spring-boot-starter-oauth2-resource-server); explicit JWT validators (timestamp, issuer, exactly audience frontend, typ at+jwt, non-empty sub) replacing the default list, which rejects at+jwt (VC-13); roles claim mapping admin->ROLE_ADMIN, user->ROLE_USER; management port 8081 in the container (Containerfile MANAGEMENT_SERVER_PORT), health only, show-details never; the hand-written /health controller became a HealthIndicator, so no second unauthenticated status surface remains (design section 10 point 3).

Proof (worktree, exit 0): ./mvnw -pl frontend -am test -> BUILD SUCCESS, 47 tests, 0 failures. Named negatives: FE-AUD-NEG and FE-OTLP-NEG pass in FrontendJwtValidatorsTest and FrontendSecurityTest (wrong audience, otlp-collector even with frontend, id_token as bearer, missing/blank sub, expired, foreign issuer all -> HTTP 401). The existing ActuatorHealthTest stays green because application.yml defaults the management port to the server port and only the container sets 8081.
---
<!-- COMMENTS:END -->
