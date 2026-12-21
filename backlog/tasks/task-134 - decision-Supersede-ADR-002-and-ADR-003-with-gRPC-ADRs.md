---
id: TASK-134
title: '[decision] Supersede ADR-002 and ADR-003 with gRPC ADRs'
status: To Do
assignee: []
created_date: '2026-12-21 20:29'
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
