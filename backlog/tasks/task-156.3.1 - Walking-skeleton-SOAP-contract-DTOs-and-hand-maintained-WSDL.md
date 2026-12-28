---
id: TASK-156.3.1
title: 'Walking skeleton: SOAP contract DTOs and hand-maintained WSDL'
status: To Do
assignee: []
created_date: '2026-12-28T15:54:33Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.2
references:
  - docs/SPECS.md
  - docs/architecture.md
  - docs/concept.md
  - docs/adr/ADR-002-spring-web-services.md
  - docs/adr/ADR-003-async-soap-with-jms-request-reply.md
parent_task_id: TASK-156.3
type: feature
ordinal: 276000
workflow_history:
  - at: '2026-12-28T15:54:34Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton contract slice (TASK-156.3.1): one-way SOAP operation calculate(a b operator) with namespace urn:mcchaos:calculator request element calculationRequest correlation ID SOAP header and hand-maintained WSDL versioned in the repository; message DTOs shared by frontend and backend; unit tests under contract/src/test.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Contract module defines the one-way SOAP request DTO with a and b and operator plus the correlation ID SOAP header under namespace urn:mcchaos:calculator
- [ ] #2 Hand-maintained WSDL is versioned in contract and matches the request elements and header
- [ ] #3 Unit tests cover the contract DTO constants and WSDL consistency
- [ ] #4 PR is green and merged with main synced 0 0
<!-- AC:END -->
