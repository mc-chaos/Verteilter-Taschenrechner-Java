---
id: TASK-34.4.3
title: '[decision] Record token propagation over SOAP and JMS in an ADR'
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:22'
updated_date: '2026-12-12 22:37'
labels: []
milestone: m-4
dependencies: []
documentation:
  - docs/adr/ADR-012-token-propagation-service-to-service.md
parent_task_id: TASK-34.4
type: task
ordinal: 68000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: one accepted ADR records token propagation in the
service-to-service path over SOAP and JMS including the Operator-Services.

Scope: the ADR fixes service identity with one client per workload and with
its own audience and its own scope for every client. The ADR fixes expressly
that service identity must not rely on `azp` alone because the spike showed
the same `azp` value on the user token and on the service token. The ADR
records that user tokens never travel over the service route. The ADR
records that service tokens without `sub` are rejected on user read paths.
The ADR distinguishes end-user roles and users from service clients in line
with condition C6. The ADR records the verification result of TASK-34.4.6 on
`aud` and `typ` because invariant I2 binds stories 34.4 and 34.5. The task
links the ADR file via `--doc` and the ADR names TASK-34.4.3 back.

Out of scope: implementation of token forwarding belongs to story 34.7. The
per-user history read rule and the owner schema belong to stories 34.3 and
34.5 and 34.6. Forwarding a user token over the service route is out of
scope. Reliance on `azp` alone is out of scope.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The ADR file exists under docs/adr/ following the naming pattern of the ADR index.
- [x] #2 The ADR has the status accepted.
- [x] #3 The ADR names TASK-34.4.3 as its triggering task.
- [x] #4 The ADR is linked in the ADR index in docs/adr/README.md.
- [x] #5 The ADR fixes token propagation over SOAP and JMS including the operator services through one client per workload with its own audience and its own scope.
- [x] #6 The ADR records that user tokens never travel over the service route and that service tokens without sub are rejected on user read paths.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:37
---
Human confirmation on 2026-12-12: the reasoning recorded in ADR-012 for rejecting the unchanged forwarded user token is confirmed by the human. An unchanged user token would additionally have to carry the backend audience, which weakens invariant I3. ADR-012 stays unchanged.
---
<!-- COMMENTS:END -->
