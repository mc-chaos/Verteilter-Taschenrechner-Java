---
id: TASK-34.7.5
title: Resource server validation and service identity in every Java service
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-14 09:02'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.5.1
  - TASK-34.7.5.2
  - TASK-34.7.5.3
  - TASK-34.7.5.4
  - TASK-34.7.5.5
  - TASK-34.7.5.6
  - TASK-34.7.5.7
parent_task_id: TASK-34.7
type: feature
ordinal: 57000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: validate JWTs in the frontend and backend and operator services by checking iss and exp and the own audience and `typ: at+jwt` and by never accepting an id_token as a bearer token; authenticate service-to-service calls with client_credentials tokens of the client-per-workload clients while user tokens never travel the service route; give the cleanup job its own client token and reject service tokens without `sub` on user read paths.

Out of scope: the browser login (TASK-34.7.6); the history schema and read rule (TASK-34.7.7).

Container task: implementation happens in the subtasks TASK-34.7.5.1 TASK-34.7.5.2 TASK-34.7.5.3 TASK-34.7.5.4 TASK-34.7.5.5 TASK-34.7.5.6 and TASK-34.7.5.7. This parent task is done when all its subtasks are done.

Order: container task, the implementation order is carried by its subtasks.
Dependencies: none of its own, it depends on all of its subtasks (TASK-34.7.5.1, TASK-34.7.5.2, TASK-34.7.5.3, TASK-34.7.5.4, TASK-34.7.5.5, TASK-34.7.5.6, TASK-34.7.5.7).
Executing role: none, it is a container.
Write area: none, the write areas are carried by its subtasks.
Proof: the container is done when all of its subtasks are done (TASK-34.7.5.1, TASK-34.7.5.2, TASK-34.7.5.3, TASK-34.7.5.4, TASK-34.7.5.5, TASK-34.7.5.6, TASK-34.7.5.7).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every Java service rejects requests without a valid token and accepts only tokens with its own audience and typ at+jwt.
- [x] #2 An id_token is never accepted as a bearer token.
- [x] #3 Service-to-service calls carry a client_credentials token and user tokens never travel the service route.
- [x] #4 The cleanup job uses its own client and a service token without sub is rejected on user read paths.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-13 14:45
---
Entered by the backlog lane on behalf of the orchestrator. | Routed from the Devil and Review gates of Story 34.5.
Duties routed to the implementation task. (1) VC-14: HMAC-SHA256 over all evaluated fields in fixed order, canonical UTF-8 with a length prefix per field, constant-time comparison, and the negative case with a flipped error flag. (2) VC-16 and F2: the frontend bearer path demands exactly audience frontend and rejects any token that also carries otlp-collector; the negative test FE-OTLP-NEG must pass. (3) SOAP-CARRIER-CC and JMS-MAC-CC are implemented here and checked in 34.7.10.
---
<!-- COMMENTS:END -->
