---
id: TASK-134
title: '[decision] Supersede ADR-002 and ADR-003 with gRPC ADRs'
status: Done
assignee: []
created_date: '2026-12-21T20:29:00Z'
updated_date: '2026-12-28T19:58:59Z'
field_updated_at:
  status: '2026-12-28T19:58:59.601Z'
  content: '2026-12-28T19:58:59.601Z'
labels: []
milestone: m-6
dependencies: []
references:
  - docs/adr/ADR-002-spring-web-services.md
  - docs/adr/ADR-003-async-soap-with-jms-request-reply.md
  - docs/adr/README.md
documentation:
  - docs/adr/ADR-016-replace-soap-with-grpc.md
type: task
ordinal: 249000
workflow_history:
  - at: '2026-12-28T19:58:59Z'
    from: To Do
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Directive of the human (2026-12-21): the SOAP service is replaced by a gRPC service. The existing SOAP ADRs ADR-002 (Spring Web Services) and ADR-003 (async SOAP with JMS request-reply) must be superseded by new gRPC ADRs. The old ADRs are marked superseded and point to the new ADR; they are not silently rewritten.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 A new ADR records the gRPC replacement and names the triggering task ID
- [ ] #2 ADR-002 and ADR-003 are marked superseded and link to the new ADR
- [ ] #3 The ADR index docs/adr/README.md lists the new ADR and the superseded status
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-28T19:58:59Z

---

Superseded and cancelled under Restart v2 (Workroot TASK-2, human decision 2026-12-28 via TASK-155): milestone m-6 Replace SOAP with gRPC is cancelled/superseded. This task was never executed; docs/adr/ADR-016-replace-soap-with-grpc.md does not exist. gRPC will be re-planned later under Restart v2. Closed with status Done per project convention for superseded tasks (TASK-50 option A).

---
<!-- COMMENTS:END -->
